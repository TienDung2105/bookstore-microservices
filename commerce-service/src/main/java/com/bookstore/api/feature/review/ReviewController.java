package com.bookstore.api.feature.review;

import com.bookstore.api.common.ApiResponse;
import com.bookstore.api.feature.review.ReviewDtos.BookReviews;
import com.bookstore.api.feature.review.ReviewDtos.Eligibility;
import com.bookstore.api.feature.review.ReviewDtos.ReviewItem;
import com.bookstore.api.feature.review.ReviewDtos.ReviewRequest;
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
@RequestMapping("/api/v1")
public class ReviewController {

    private final ReviewService service;

    public ReviewController(ReviewService service) {
        this.service = service;
    }

    /** Công khai (GET /books/** đã permitAll); nếu có token thì đánh dấu đánh giá của chính người xem. */
    @GetMapping("/books/{bookId}/reviews")
    public ApiResponse<BookReviews> list(@AuthenticationPrincipal CurrentUser viewer, @PathVariable Long bookId,
                                         @RequestParam(required = false) Integer rating,
                                         @RequestParam(defaultValue = "0") int page,
                                         @RequestParam(defaultValue = "10") int size) {
        return ApiResponse.ok(service.list(bookId, rating, viewer == null ? null : viewer.id(), page, size));
    }

    @GetMapping("/reviews/eligibility")
    public ApiResponse<Eligibility> eligibility(@AuthenticationPrincipal CurrentUser user, @RequestParam Long bookId) {
        return ApiResponse.ok(service.eligibility(user.id(), bookId));
    }

    @PostMapping("/reviews")
    public ApiResponse<ReviewItem> submit(@AuthenticationPrincipal CurrentUser user, @Valid @RequestBody ReviewRequest request) {
        return ApiResponse.ok("Cảm ơn bạn đã đánh giá", service.submit(user.id(), request));
    }
}
