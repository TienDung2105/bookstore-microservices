package com.bookstore.api.feature.inventory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.bookstore.api.common.ApiException;
import com.bookstore.api.domain.entity.BookEntity;
import com.bookstore.api.feature.inventory.InventoryDtos.UpdateInventoryRequest;
import java.math.BigDecimal;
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
class InventoryServiceTest {

    @Mock InventoryRepository books;
    @InjectMocks InventoryService service;
    BookEntity book;

    @BeforeEach
    void setUp() {
        book = new BookEntity();
        book.setId(1L);
        book.setTitle("Tôi thấy hoa vàng trên cỏ xanh");
        book.setPrice(new BigDecimal("95000"));
        book.setStock(10);
        book.setLowStockThreshold(5);
        when(books.findForUpdate(1L)).thenReturn(Optional.of(book));
        when(books.save(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void adjustmentAddsAndRemovesStock() {
        assertThat(service.update(1L, new UpdateInventoryRequest(null, 15, null, null, null)).stock()).isEqualTo(25);
        assertThat(service.update(1L, new UpdateInventoryRequest(null, -22, null, null, null)).level()).isEqualTo("LOW");
    }

    @Test
    void cannotRemoveMoreThanInStock() {
        assertThatThrownBy(() -> service.update(1L, new UpdateInventoryRequest(null, -11, null, null, null)))
                .isInstanceOf(ApiException.class).hasMessageContaining("còn 10");
    }

    @Test
    void stockAndAdjustmentAreExclusive() {
        assertThatThrownBy(() -> service.update(1L, new UpdateInventoryRequest(3, 1, null, null, null)))
                .isInstanceOf(ApiException.class);
    }

    @Test
    void priceChangeKeepsListPriceRule() {
        book.setListPrice(new BigDecimal("100000"));
        assertThatThrownBy(() -> service.update(1L, new UpdateInventoryRequest(null, null, new BigDecimal("120000"), null, null)))
                .isInstanceOf(ApiException.class).hasMessageContaining("Giá bìa");
        var item = service.update(1L, new UpdateInventoryRequest(0, null, new BigDecimal("80000"), null, 3));
        assertThat(item.level()).isEqualTo("OUT");
        assertThat(item.price()).isEqualByComparingTo("80000");
        assertThat(item.lowStockThreshold()).isEqualTo(3);
    }

    @Test
    void isbnLookupStripsHyphens() {
        book.setIsbn("9786041085258");
        when(books.findByIsbn("9786041085258")).thenReturn(Optional.of(book));
        assertThat(service.findByIsbn("978-604-1-08525-8").id()).isEqualTo(1L);
    }

    @Test
    void unknownLevelIsRejected() {
        assertThatThrownBy(() -> service.search(null, "weird", 0, 20)).isInstanceOf(ApiException.class);
    }
}
