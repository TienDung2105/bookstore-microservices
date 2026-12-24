package com.bookstore.api.internal;

import com.bookstore.api.common.WorkflowDtos.*;
import com.bookstore.api.feature.cart.CartCheckoutService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/internal/cart")
public class CartInternalController {
  private final CartCheckoutService checkout;
  private final com.bookstore.api.repository.CartItemRepository items;

  public CartInternalController(
      CartCheckoutService checkout, com.bookstore.api.repository.CartItemRepository items) {
    this.checkout = checkout;
    this.items = items;
  }

  @GetMapping("/{user}")
  public java.util.List<Quantity> items(@PathVariable Long user) {
    return items.findByUserIdOrderById(user).stream()
        .map(i -> new Quantity(i.getBookId(), i.getQuantity()))
        .toList();
  }

  public record Request(Long userId, String key) {}

  @PostMapping("/freeze")
  public CartSnapshot freeze(@RequestBody Request r) {
    return checkout.freeze(r.userId(), r.key());
  }

  @PostMapping("/consume")
  public void consume(@RequestBody Request r) {
    checkout.finish(r.userId(), r.key(), true);
  }

  @PostMapping("/release")
  public void release(@RequestBody Request r) {
    checkout.finish(r.userId(), r.key(), false);
  }
}
