package com.bookstore.api.feature.cart;

import com.bookstore.api.common.ApiResponse;
import com.bookstore.api.feature.cart.CartDtos.AddItemRequest;
import com.bookstore.api.feature.cart.CartDtos.CartResponse;
import com.bookstore.api.feature.cart.CartDtos.UpdateItemRequest;
import com.bookstore.api.security.CurrentUser;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/cart")
public class CartController {

    private final CartService service;

    public CartController(CartService service) {
        this.service = service;
    }

    @GetMapping
    public ApiResponse<CartResponse> get(@AuthenticationPrincipal CurrentUser user) {
        return ApiResponse.ok(service.get(user.id()));
    }

    @PostMapping("/items")
    public ApiResponse<CartResponse> add(@AuthenticationPrincipal CurrentUser user, @Valid @RequestBody AddItemRequest request) {
        return ApiResponse.ok("Đã thêm vào giỏ hàng", service.add(user.id(), request.bookId(), request.quantity()));
    }

    @PutMapping("/items/{bookId}")
    public ApiResponse<CartResponse> update(@AuthenticationPrincipal CurrentUser user, @PathVariable Long bookId,
                                            @Valid @RequestBody UpdateItemRequest request) {
        return ApiResponse.ok(service.update(user.id(), bookId, request.quantity()));
    }

    @DeleteMapping("/items/{bookId}")
    public ApiResponse<CartResponse> remove(@AuthenticationPrincipal CurrentUser user, @PathVariable Long bookId) {
        return ApiResponse.ok("Đã xóa khỏi giỏ hàng", service.remove(user.id(), bookId));
    }
}
