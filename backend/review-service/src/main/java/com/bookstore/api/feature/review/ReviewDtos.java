package com.bookstore.api.feature.review;

import com.bookstore.api.common.PageResponse;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;

public final class ReviewDtos {

  private ReviewDtos() {}

  public record ReviewRequest(
      @NotNull(message = "Thiếu mã sách") Long bookId,
      @NotNull(message = "Vui lòng chọn số sao")
          @Min(value = 1, message = "Tối thiểu 1 sao")
          @Max(value = 5, message = "Tối đa 5 sao")
          Integer rating,
      @Size(max = 2000, message = "Nội dung tối đa 2000 ký tự") String content) {}

  public record ReviewItem(
      Long id,
      String reviewerName,
      int rating,
      String content,
      Instant createdAt,
      Instant updatedAt,
      boolean mine) {}

  /** distribution[i] là số đánh giá (5 - i) sao, tức phần tử đầu là 5 sao. */
  public record ReviewSummary(double average, long count, List<Long> distribution) {}

  public record BookReviews(
      Long bookId, String bookTitle, ReviewSummary summary, PageResponse<ReviewItem> reviews) {}

  public record Eligibility(Long bookId, boolean eligible, String reason, ReviewItem existing) {}
}
