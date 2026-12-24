package com.bookstore.api.feature.cart;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.when;

import com.bookstore.api.common.ApiException;
import com.bookstore.api.domain.entity.BookEntity;
import com.bookstore.api.domain.entity.CartItemEntity;
import com.bookstore.api.repository.CartItemRepository;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class CartServiceTest {

    @Mock CartItemRepository cartItems;
    @Mock CartBookRepository books;
    @InjectMocks CartService service;
    final List<CartItemEntity> stored = new ArrayList<>();
    BookEntity book;

    @BeforeEach
    void setUp() {
        book = book(1L, "ACTIVE", 5, "50000");
        when(books.findById(1L)).thenReturn(Optional.of(book));
        when(books.findByIdIn(anyCollection())).thenAnswer(inv -> List.of(book));
        when(cartItems.findByUserIdOrderById(7L)).thenReturn(stored);
        when(cartItems.save(any())).thenAnswer(inv -> {
            CartItemEntity e = inv.getArgument(0);
            if (!stored.contains(e)) stored.add(e);
            return e;
        });
        when(cartItems.findByUserIdAndBookIdForUpdate(7L, 1L)).thenAnswer(inv -> stored.stream().findFirst());
    }

    private static BookEntity book(long id, String status, int stock, String price) {
        BookEntity b = new BookEntity();
        b.setId(id);
        b.setTitle("Mắt biếc");
        b.setStatus(status);
        b.setStock(stock);
        b.setPrice(new BigDecimal(price));
        return b;
    }

    @Test
    void addingSameBookMergesQuantity() {
        service.add(7L, 1L, 2);
        var cart = service.add(7L, 1L, 2);
        assertThat(cart.items()).hasSize(1);
        assertThat(cart.totalQuantity()).isEqualTo(4);
        assertThat(cart.subtotal()).isEqualByComparingTo("200000");
    }

    @Test
    void cannotExceedStock() {
        service.add(7L, 1L, 4);
        assertThatThrownBy(() -> service.add(7L, 1L, 2)).isInstanceOf(ApiException.class).hasMessageContaining("Chỉ còn 5");
    }

    @Test
    void inactiveOrOutOfStockBookCannotBeAdded() {
        book.setStock(0);
        assertThatThrownBy(() -> service.add(7L, 1L, 1)).hasMessageContaining("hết hàng");
        book.setStock(3);
        book.setStatus("INACTIVE");
        assertThatThrownBy(() -> service.add(7L, 1L, 1)).hasMessageContaining("ngừng kinh doanh");
    }

    @Test
    void unavailableItemsAreExcludedFromSubtotal() {
        service.add(7L, 1L, 3);
        book.setStock(2);
        var cart = service.get(7L);
        assertThat(cart.hasUnavailable()).isTrue();
        assertThat(cart.subtotal()).isEqualByComparingTo("0");
        assertThat(cart.items().get(0).note()).contains("Chỉ còn 2");
    }

    @Test
    void updateMissingItemFails() {
        assertThatThrownBy(() -> service.update(7L, 1L, 2)).isInstanceOf(ApiException.class);
    }
}
