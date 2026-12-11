package com.bookstore.api.internal;

import com.bookstore.api.common.WorkflowDtos.Rating;
import com.bookstore.api.feature.review.ReviewQueryRepository;
import java.util.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/internal/reviews")
public class ReviewInternalController {
  private final ReviewQueryRepository reviews;

  public ReviewInternalController(ReviewQueryRepository reviews) {
    this.reviews = reviews;
  }

  @PostMapping("/ratings")
  public List<Rating> ratings(@RequestBody List<Long> ids) {
    return ids.stream()
        .map(
            id -> {
              long total = 0, stars = 0;
              for (var row : reviews.distribution(id)) {
                long n = ((Number) row[1]).longValue();
                total += n;
                stars += ((Number) row[0]).longValue() * n;
              }
              return new Rating(
                  id, total == 0 ? 0 : Math.round(10.0 * stars / total) / 10.0, total);
            })
        .toList();
  }
}
