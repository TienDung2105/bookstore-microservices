package com.bookstore.api.feature.order;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class OrderDtos {

  private OrderDtos() {}

  public record PreviewRequest(@Size(max = 40) String promotionCode) {}

  public record CheckoutRequest(
      @NotBlank(message = "Vui lòng nhập tên người nhận") @Size(max = 120) String recipientName,
      @NotBlank(message = "Vui lòng nhập số điện thoại")
          @Pattern(regexp = "^0\\d{9}$", message = "Số điện thoại gồm 10 chữ số, bắt đầu bằng 0")
          String recipientPhone,
      @NotBlank(message = "Vui lòng nhập địa chỉ giao hàng")
          @Size(min = 10, max = 500, message = "Địa chỉ quá ngắn")
          String shippingAddress,
      @Size(max = 500) String note,
      @Size(max = 40) String promotionCode,
      @Pattern(regexp = "COD", message = "Hiện chỉ hỗ trợ thanh toán khi nhận hàng")
          String paymentMethod,
      @DecimalMin("0") BigDecimal expectedTotal) {
    public CheckoutRequest(
        String recipientName,
        String recipientPhone,
        String shippingAddress,
        String note,
        String promotionCode,
        String paymentMethod) {
      this(
          recipientName, recipientPhone, shippingAddress, note, promotionCode, paymentMethod, null);
    }
  }

  public record CancelRequest(@Size(max = 255) String reason) {}

  public record LineItem(
      Long bookId,
      String title,
      String isbn,
      String imageUrl,
      BigDecimal unitPrice,
      int quantity,
      BigDecimal lineTotal) {}

  /** applied = false kèm message khi mã không dùng được; đơn vẫn tính được với giảm giá 0. */
  public record PromotionResult(String code, String name, boolean applied, String message) {}

  public record OrderPreview(
      List<LineItem> items,
      BigDecimal subtotal,
      BigDecimal discount,
      BigDecimal shippingFee,
      BigDecimal total,
      PromotionResult promotion,
      String recipientName,
      String recipientPhone,
      String shippingAddress,
      List<String> problems) {}

  public record OrderSummary(
      Long id,
      String code,
      String status,
      int itemCount,
      String firstTitle,
      String firstImageUrl,
      BigDecimal total,
      Instant createdAt) {}

  public record OrderDetail(
      Long id,
      String code,
      String status,
      String recipientName,
      String recipientPhone,
      String shippingAddress,
      String note,
      String paymentMethod,
      String promotionCode,
      BigDecimal subtotal,
      BigDecimal discount,
      BigDecimal shippingFee,
      BigDecimal total,
      String cancelReason,
      boolean cancellable,
      List<LineItem> items,
      Instant createdAt,
      Instant updatedAt) {}
}
