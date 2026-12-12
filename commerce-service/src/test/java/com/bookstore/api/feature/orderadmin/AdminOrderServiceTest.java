package com.bookstore.api.feature.orderadmin;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.when;

import com.bookstore.api.common.ApiException;
import com.bookstore.api.domain.entity.BookEntity;
import com.bookstore.api.domain.entity.OrderEntity;
import com.bookstore.api.domain.entity.OrderItemEntity;
import com.bookstore.api.domain.entity.PromotionEntity;
import com.bookstore.api.repository.PromotionRepository;
import java.math.BigDecimal;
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
class AdminOrderServiceTest {

    @Mock AdminOrderRepository orders;
    @Mock AdminOrderStockRepository books;
    @Mock PromotionRepository promotions;
    @Mock com.bookstore.api.internal.IdentityClient identity;
    @InjectMocks AdminOrderService service;
    OrderEntity order;
    BookEntity book;

    @BeforeEach
    void setUp() {
        order = new OrderEntity();
        order.setId(42L);
        order.setUserId(3L);
        order.setStatus("PENDING");
        order.setTotal(new BigDecimal("190000"));
        order.setPromotionCode("SACH10");
        OrderItemEntity item = new OrderItemEntity();
        item.setBookId(1L);
        item.setQuantity(2);
        order.addItem(item);
        book = new BookEntity();
        book.setId(1L);
        book.setStock(3);
        when(orders.lockById(42L)).thenReturn(Optional.of(order));
        when(orders.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(identity.account(3L)).thenReturn(Optional.of(
                new com.bookstore.api.common.InternalDtos.Account(3L, "khach@nhanam.vn", "Khách", null, "")));
        when(books.lockByIds(anyCollection())).thenReturn(List.of(book));
    }

    @Test
    void followsHappyPath() {
        assertThat(service.updateStatus(42L, "confirmed", null).nextStatuses()).containsExactly("SHIPPING", "CANCELLED");
        assertThat(service.updateStatus(42L, "SHIPPING", null).nextStatuses()).containsExactly("COMPLETED");
        var done = service.updateStatus(42L, "COMPLETED", null);
        assertThat(done.status()).isEqualTo("COMPLETED");
        assertThat(done.nextStatuses()).isEmpty();
        assertThat(done.customerEmail()).isEqualTo("khach@nhanam.vn");
    }

    @Test
    void cannotSkipOrGoBack() {
        assertThatThrownBy(() -> service.updateStatus(42L, "COMPLETED", null)).isInstanceOf(ApiException.class);
        order.setStatus("SHIPPING");
        assertThatThrownBy(() -> service.updateStatus(42L, "CANCELLED", null)).isInstanceOf(ApiException.class);
    }

    @Test
    void cancelRestoresStockAndPromotionUsage() {
        PromotionEntity p = new PromotionEntity();
        p.setUsedCount(4);
        when(promotions.findByCodeForUpdate("SACH10")).thenReturn(Optional.of(p));
        var result = service.updateStatus(42L, "CANCELLED", "Hết hàng ở kho");
        assertThat(result.cancelReason()).isEqualTo("Hết hàng ở kho");
        assertThat(book.getStock()).isEqualTo(5);
        assertThat(p.getUsedCount()).isEqualTo(3);
    }

    @Test
    void parsesOrderCodes() {
        assertThat(AdminOrderService.parseOrderCode("NN000042")).isEqualTo(42L);
        assertThat(AdminOrderService.parseOrderCode("#7")).isEqualTo(7L);
        assertThat(AdminOrderService.parseOrderCode("0912345678")).isNull();
        assertThat(AdminOrderService.parseOrderCode("Nguyễn")).isNull();
    }

    @Test
    void countsIncludeEveryStatus() {
        when(orders.countByStatus()).thenReturn(List.<Object[]>of(new Object[]{"PENDING", 2L}, new Object[]{"COMPLETED", 5L}));
        var counts = service.counts();
        assertThat(counts.total()).isEqualTo(7);
        assertThat(counts.counts()).containsEntry("SHIPPING", 0L).containsEntry("COMPLETED", 5L);
    }
}
