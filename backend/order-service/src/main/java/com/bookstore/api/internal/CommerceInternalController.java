package com.bookstore.api.internal;

import com.bookstore.api.common.InternalDtos.Count;
import com.bookstore.api.common.InternalHttp;
import com.bookstore.api.feature.order.OrderService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/internal")
public class CommerceInternalController {
  private final InternalHttp internal;
  private final OrderService orders;

  public CommerceInternalController(InternalHttp internal, OrderService orders) {
    this.internal = internal;
    this.orders = orders;
  }

  @GetMapping("/users/{userId}/order-count")
  Count orderCount(
      @RequestHeader(value = InternalHttp.HEADER, required = false) String key,
      @PathVariable Long userId) {
    internal.requireKey(key);
    return new Count(orders.countForCustomer(userId));
  }

  @org.springframework.beans.factory.annotation.Autowired
  private com.bookstore.api.repository.OrderItemRepository orderItems;

  @org.springframework.web.bind.annotation.GetMapping("/orders/bought")
  public boolean bought(
      @org.springframework.web.bind.annotation.RequestParam Long userId,
      @org.springframework.web.bind.annotation.RequestParam Long bookId) {
    return orderItems.wasBoughtInStatus(bookId, userId, "COMPLETED");
  }
}
