package com.bookstore.api.feature.order;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.bookstore.api.common.ApiException;
import com.bookstore.api.domain.entity.BookEntity;
import com.bookstore.api.domain.entity.CartItemEntity;
import com.bookstore.api.domain.entity.OrderEntity;
import com.bookstore.api.domain.entity.OrderItemEntity;
import com.bookstore.api.domain.entity.PromotionEntity;
import com.bookstore.api.feature.order.OrderDtos.CheckoutRequest;
import com.bookstore.api.repository.CartItemRepository;
import com.bookstore.api.repository.PromotionRepository;
import com.bookstore.api.internal.IdentityClient;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class OrderServiceTest {

    @Mock CustomerOrderRepository orders;
    @Mock CartItemRepository cartItems;
    @Mock OrderBookRepository books;
    @Mock PromotionRepository promotions;
    @Mock IdentityClient identity;
    OrderService service;
    BookEntity book;
    CartItemEntity entry;

    @BeforeEach
    void setUp() {
        service = new OrderService(orders, cartItems, books, promotions, identity, Clock.fixed(OrderPricingTest.NOW, ZoneOffset.UTC));
        book = new BookEntity();
        book.setId(1L);
        book.setTitle("Cho tôi xin một vé đi tuổi thơ");
        book.setStatus("ACTIVE");
        book.setStock(5);
        book.setPrice(new BigDecimal("80000"));
        entry = new CartItemEntity();
        entry.setUserId(9L);
        entry.setBookId(1L);
        entry.setQuantity(2);
        when(cartItems.findLockedByUserId(9L)).thenReturn(List.of(entry));
        when(books.lockByIds(anyCollection())).thenReturn(List.of(book));
        when(orders.save(any())).thenAnswer(inv -> {
            OrderEntity o = inv.getArgument(0);
            o.setId(15L);
            return o;
        });
    }

    private CheckoutRequest request(String code) {
        return new CheckoutRequest("Trần Khánh Huyền", "0912345678", "12 Nguyễn Trãi, Thanh Xuân, Hà Nội", "", code, "COD");
    }

    @Test
    void checkoutDecrementsStockAndClearsCart() {
        var order = service.checkout(9L, request(null));
        assertThat(book.getStock()).isEqualTo(3);
        assertThat(order.subtotal()).isEqualByComparingTo("160000");
        assertThat(order.shippingFee()).isEqualByComparingTo("30000");
        assertThat(order.total()).isEqualByComparingTo("190000");
        assertThat(order.code()).isEqualTo("NN000015");
        verify(cartItems).deleteAll(List.of(entry));
    }

    @Test
    void rejectsPriceChangeBeforeModifyingStockOrCreatingOrder() {
        var request = new CheckoutRequest("Test", "0912345678", "12 Nguyễn Trãi, Hà Nội", "", null, "COD",
                new BigDecimal("180000"));
        assertThatThrownBy(() -> service.checkout(9L, request))
                .isInstanceOf(ApiException.class).hasMessageContaining("Tổng tiền đã thay đổi");
        assertThat(book.getStock()).isEqualTo(5);
        verify(orders, never()).save(any());
        verify(cartItems, never()).deleteAll(any());
    }

    @Test
    void checkoutFailsWhenStockIsShort() {
        book.setStock(1);
        assertThatThrownBy(() -> service.checkout(9L, request(null))).isInstanceOf(ApiException.class).hasMessageContaining("chỉ còn 1");
    }

    @Test
    void checkoutAppliesPromotionAndCountsUsage() {
        PromotionEntity p = OrderPricingTest.promo("percent", "10", null, "0");
        when(promotions.findByCodeForUpdate("SACH10")).thenReturn(Optional.of(p));
        var order = service.checkout(9L, request(" sach10 "));
        assertThat(order.discount()).isEqualByComparingTo("16000");
        assertThat(order.promotionCode()).isEqualTo("SACH10");
        assertThat(p.getUsedCount()).isEqualTo(1);
    }

    @Test
    void cancelRestoresStockOnlyForPendingOrders() {
        OrderEntity order = new OrderEntity();
        order.setId(15L);
        order.setUserId(9L);
        order.setStatus("PENDING");
        order.setSubtotal(BigDecimal.ZERO);
        OrderItemEntity item = new OrderItemEntity();
        item.setBookId(1L);
        item.setQuantity(2);
        item.setUnitPrice(new BigDecimal("80000"));
        item.setLineTotal(new BigDecimal("160000"));
        order.addItem(item);
        when(orders.lockMine(15L, 9L)).thenReturn(Optional.of(order));
        var result = service.cancel(9L, 15L, null);
        assertThat(result.status()).isEqualTo("CANCELLED");
        assertThat(book.getStock()).isEqualTo(7);
        assertThatThrownBy(() -> service.cancel(9L, 15L, null)).isInstanceOf(ApiException.class);
    }
}
