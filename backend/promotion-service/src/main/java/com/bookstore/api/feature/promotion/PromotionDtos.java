package com.bookstore.api.feature.promotion;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;

public final class PromotionDtos {

  private PromotionDtos() {}

  public record PromotionRequest(
      @NotBlank(message = "Vui lòng nhập mã")
          @Pattern(
              regexp = "^[A-Za-z0-9_-]{3,40}$",
              message = "Mã gồm 3–40 ký tự chữ, số, '-' hoặc '_'")
          String code,
      @NotBlank(message = "Vui lòng nhập tên chương trình") @Size(max = 160) String name,
      @NotBlank @Pattern(regexp = "percent|fixed", message = "Loại giảm giá không hợp lệ")
          String discountType,
      @NotNull(message = "Vui lòng nhập mức giảm")
          @DecimalMin(value = "0", inclusive = false, message = "Mức giảm phải lớn hơn 0")
          BigDecimal amount,
      @DecimalMin(value = "0", message = "Giảm tối đa không được âm") BigDecimal maxDiscount,
      @DecimalMin(value = "0", message = "Giá trị đơn tối thiểu không được âm") BigDecimal minOrder,
      @Min(value = 1, message = "Số lượt phải lớn hơn 0") Integer usageLimit,
      @NotNull(message = "Vui lòng chọn ngày bắt đầu") Instant startsAt,
      @NotNull(message = "Vui lòng chọn ngày kết thúc") Instant endsAt,
      Boolean active) {}

  /** state: RUNNING, UPCOMING, EXPIRED, DISABLED hoặc EXHAUSTED (hết lượt). */
  public record PromotionResponse(
      Long id,
      String code,
      String name,
      String discountType,
      BigDecimal amount,
      BigDecimal maxDiscount,
      BigDecimal minOrder,
      Integer usageLimit,
      int usedCount,
      Instant startsAt,
      Instant endsAt,
      boolean active,
      String state) {}

  public record DeleteResult(boolean deleted) {}
}
