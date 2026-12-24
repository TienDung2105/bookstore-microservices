package com.bookstore.api.feature.orderadmin;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public final class AdminOrderDtos {

    private AdminOrderDtos() { }

    public record UpdateStatusRequest(@NotBlank(message = "Vui lòng chọn trạng thái") String status,
                                      @Size(max = 255) String reason) { }

    public record AdminOrderSummary(Long id, String code, String status, String recipientName, String recipientPhone,
                                    int itemCount, BigDecimal total, Instant createdAt) { }

    public record AdminOrderLine(Long bookId, String title, String isbn, String imageUrl, BigDecimal unitPrice,
                                 int quantity, BigDecimal lineTotal) { }

    public record AdminOrderDetail(Long id, String code, String status, Long userId, String customerEmail,
                                   String customerName, String recipientName, String recipientPhone,
                                   String shippingAddress, String note, String paymentMethod, String promotionCode,
                                   BigDecimal subtotal, BigDecimal discount, BigDecimal shippingFee, BigDecimal total,
                                   String cancelReason, List<String> nextStatuses, List<AdminOrderLine> items,
                                   Instant createdAt, Instant updatedAt) { }

    public record StatusCounts(Map<String, Long> counts, long total) { }
}
