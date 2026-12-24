package com.bookstore.api.feature.cart;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.List;

public final class CartDtos {

  private CartDtos() {}

  public static final int MAX_QUANTITY = 99;

  public record AddItemRequest(
      @NotNull(message = "Thiếu mã sách") Long bookId,
      @Min(value = 1, message = "Số lượng tối thiểu là 1")
          @Max(value = MAX_QUANTITY, message = "Số lượng tối đa là 99")
          Integer quantity) {}

  public record UpdateItemRequest(
      @NotNull(message = "Vui lòng nhập số lượng")
          @Min(value = 1, message = "Số lượng tối thiểu là 1")
          @Max(value = MAX_QUANTITY, message = "Số lượng tối đa là 99")
          Integer quantity) {}

  /** available = false khi sách ngừng bán hoặc không đủ tồn kho cho số lượng trong giỏ. */
  public record CartItem(
      Long bookId,
      String title,
      String author,
      String imageUrl,
      BigDecimal price,
      BigDecimal listPrice,
      int stock,
      int quantity,
      BigDecimal lineTotal,
      boolean available,
      String note) {}

  public record CartResponse(
      List<CartItem> items, int totalQuantity, BigDecimal subtotal, boolean hasUnavailable) {}
}
