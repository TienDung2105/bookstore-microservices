package com.bookstore.api.feature.review;

import com.bookstore.api.common.ApiException;
import com.bookstore.api.common.BookClient;
import com.bookstore.api.common.PageResponse;
import com.bookstore.api.common.ServiceHttp;
import com.bookstore.api.domain.entity.ReviewEntity;
import com.bookstore.api.feature.review.ReviewDtos.BookReviews;
import com.bookstore.api.feature.review.ReviewDtos.Eligibility;
import com.bookstore.api.feature.review.ReviewDtos.ReviewItem;
import com.bookstore.api.feature.review.ReviewDtos.ReviewRequest;
import com.bookstore.api.feature.review.ReviewDtos.ReviewSummary;
import com.bookstore.api.internal.IdentityClient;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * UC09 Đánh giá sách: chỉ khách đã nhận hàng (đơn COMPLETED) mới được đánh giá, mỗi sách một lần
 * (có thể sửa).
 */
@Service
public class ReviewService {

  private final ReviewQueryRepository reviews;
  private final ServiceHttp http;
  private final BookClient books;

  private final IdentityClient identity;
  private final Clock clock;

  public ReviewService(
      ReviewQueryRepository reviews,
      ServiceHttp http,
      BookClient books,
      IdentityClient identity,
      Clock clock) {
    this.identity = identity;
    this.clock = clock;
    this.reviews = reviews;
    this.http = http;
    this.books = books;
  }

  @Transactional(readOnly = true)
  public BookReviews list(Long bookId, Integer rating, Long viewerId, int page, int size) {
    var book = books.raw().stream().filter(b -> b.getId().equals(bookId)).findFirst();
    if (book.isEmpty() || "DRAFT".equals(book.get().getStatus())) {
      throw ApiException.notFound("Sách không tồn tại");
    }
    if (rating != null && (rating < 1 || rating > 5)) {
      throw ApiException.badRequest("Số sao phải từ 1 đến 5");
    }
    Page<ReviewEntity> result =
        reviews.findVisible(
            bookId, rating, PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50)));
    Map<Long, String> names =
        names(result.getContent().stream().map(ReviewEntity::getUserId).distinct().toList());
    return new BookReviews(
        bookId,
        book.get().getTitle(),
        summary(bookId),
        PageResponse.of(result, r -> toItem(r, names.get(r.getUserId()), viewerId)));
  }

  @Transactional(readOnly = true)
  public Eligibility eligibility(Long userId, Long bookId) {
    ReviewEntity own = ownReview(userId, bookId);
    ReviewItem existing = own == null ? null : toItem(own, null, userId);
    if (!bought(bookId, userId)) {
      return new Eligibility(
          bookId, false, "Bạn cần mua và nhận sách này trước khi đánh giá", existing);
    }
    return new Eligibility(bookId, true, null, existing);
  }

  @Transactional
  public ReviewItem submit(Long userId, ReviewRequest request) {
    if (books.raw().stream()
        .noneMatch(b -> b.getId().equals(request.bookId()) && !"DRAFT".equals(b.getStatus()))) {
      throw ApiException.notFound("Sách không tồn tại");
    }
    if (!bought(request.bookId(), userId)) {
      throw ApiException.forbidden("Bạn cần mua và nhận sách này trước khi đánh giá");
    }
    ReviewEntity review = ownReview(userId, request.bookId());
    if (review == null) {
      review = new ReviewEntity();
      review.setUserId(userId);
      review.setBookId(request.bookId());
    }
    if (!review.isActive()) {
      throw ApiException.forbidden("Đánh giá của bạn cho sách này đã bị ẩn bởi quản trị viên");
    }
    review.setRating(request.rating());
    review.setContent(request.content() == null ? "" : request.content().trim());
    review.setUpdatedAt(clock.instant());
    ReviewEntity saved = reviews.save(review);
    return toItem(saved, null, userId);
  }

  private boolean bought(Long bookId, Long userId) {
    return Boolean.TRUE.equals(
        http.get(
            "order",
            "/internal/orders/bought?bookId=" + bookId + "&userId=" + userId,
            Boolean.class));
  }

  private ReviewEntity ownReview(Long userId, Long bookId) {
    return reviews.findByUserIdAndBookId(userId, bookId).orElse(null);
  }

  ReviewSummary summary(Long bookId) {
    long[] buckets = new long[5];
    long count = 0;
    long totalStars = 0;
    for (Object[] row : reviews.distribution(bookId)) {
      int stars = ((Number) row[0]).intValue();
      long n = ((Number) row[1]).longValue();
      if (stars >= 1 && stars <= 5) {
        buckets[5 - stars] = n;
        count += n;
        totalStars += stars * n;
      }
    }
    double average =
        count == 0
            ? 0
            : BigDecimal.valueOf(totalStars)
                .divide(BigDecimal.valueOf(count), 1, RoundingMode.HALF_UP)
                .doubleValue();
    List<Long> distribution = new ArrayList<>();
    for (long b : buckets) {
      distribution.add(b);
    }
    return new ReviewSummary(average, count, distribution);
  }

  private Map<Long, String> names(List<Long> ids) {
    Map<Long, String> map = new HashMap<>();
    if (!ids.isEmpty()) {
      identity.accounts(ids).forEach(account -> map.put(account.id(), account.fullName()));
    }
    return map;
  }

  /** Ẩn bớt họ tên người khác: "Trần Khánh Huyền" → "Trần K. H.". */
  static String displayName(String fullName) {
    if (fullName == null || fullName.isBlank()) {
      return "Khách hàng";
    }
    String[] parts = fullName.trim().split("\\s+");
    StringBuilder sb = new StringBuilder(parts[0]);
    for (int i = 1; i < parts.length; i++) {
      sb.append(' ').append(Character.toUpperCase(parts[i].charAt(0))).append('.');
    }
    return sb.toString();
  }

  private static ReviewItem toItem(ReviewEntity r, String fullName, Long viewerId) {
    boolean mine = viewerId != null && viewerId.equals(r.getUserId());
    return new ReviewItem(
        r.getId(),
        mine ? "Bạn" : displayName(fullName),
        r.getRating(),
        r.getContent(),
        r.getCreatedAt(),
        r.getUpdatedAt(),
        mine);
  }
}
