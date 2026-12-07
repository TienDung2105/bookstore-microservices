package com.bookstore.api.feature.order;

import com.bookstore.api.common.ApiResponse;
import com.bookstore.api.common.PageResponse;
import com.bookstore.api.feature.order.OrderDtos.CancelRequest;
import com.bookstore.api.feature.order.OrderDtos.CheckoutRequest;
import com.bookstore.api.feature.order.OrderDtos.OrderDetail;
import com.bookstore.api.feature.order.OrderDtos.OrderPreview;
import com.bookstore.api.feature.order.OrderDtos.OrderSummary;
import com.bookstore.api.feature.order.OrderDtos.PreviewRequest;
import com.bookstore.api.security.CurrentUser;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/orders")
public class OrderController {

  private final OrderService service;

  public OrderController(OrderService service) {
    this.service = service;
  }

  @PostMapping("/preview")
  public ApiResponse<OrderPreview> preview(
      @AuthenticationPrincipal CurrentUser user,
      @Valid @RequestBody(required = false) PreviewRequest request) {
    return ApiResponse.ok(
        service.preview(user.id(), request == null ? null : request.promotionCode()));
  }

  @PostMapping
  public ApiResponse<OrderDetail> checkout(
      @AuthenticationPrincipal CurrentUser user,
      @Valid @RequestBody CheckoutRequest request,
      @org.springframework.web.bind.annotation.RequestHeader(
              value = "Idempotency-Key",
              required = false)
          String key) {
    return ApiResponse.ok(
        "Đặt hàng thành công",
        service.checkout(
            user.id(), request, key == null ? java.util.UUID.randomUUID().toString() : key));
  }

  @GetMapping
  public ApiResponse<PageResponse<OrderSummary>> list(
      @AuthenticationPrincipal CurrentUser user,
      @RequestParam(required = false) String status,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int size) {
    return ApiResponse.ok(service.list(user.id(), status, page, size));
  }

  @GetMapping("/{id}")
  public ApiResponse<OrderDetail> get(
      @AuthenticationPrincipal CurrentUser user, @PathVariable Long id) {
    return ApiResponse.ok(service.get(user.id(), id));
  }

  @PostMapping("/{id}/cancel")
  public ApiResponse<OrderDetail> cancel(
      @AuthenticationPrincipal CurrentUser user,
      @PathVariable Long id,
      @Valid @RequestBody(required = false) CancelRequest request) {
    return ApiResponse.ok(
        "Đã hủy đơn hàng",
        service.cancel(user.id(), id, request == null ? null : request.reason()));
  }
}
