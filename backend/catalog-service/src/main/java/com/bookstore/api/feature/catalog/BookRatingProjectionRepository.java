package com.bookstore.api.feature.catalog;

import com.bookstore.api.common.*;
import com.bookstore.api.repository.BookRepository;
import java.util.*;
import org.springframework.stereotype.Component;

@Component
public class BookRatingProjectionRepository {
  private final ServiceHttp http;
  private final BookRepository books;

  public BookRatingProjectionRepository(ServiceHttp http, BookRepository books) {
    this.http = http;
    this.books = books;
  }

  public record RatingRow(Long bookId, Double average, Long total) {
    public Long getBookId() {
      return bookId;
    }

    public Double getAverage() {
      return average;
    }

    public Long getTotal() {
      return total;
    }
  }

  public List<RatingRow> ratings(Collection<Long> ids) {
    if (ids.isEmpty()) return List.of();
    return Arrays.stream(
            http.post("review", "/internal/reviews/ratings", ids, WorkflowDtos.Rating[].class))
        .map(r -> new RatingRow(r.bookId(), r.average(), r.total()))
        .toList();
  }

  public long countActiveInCategory(Long id) {
    return books.countByStatusAndCategoryId("ACTIVE", id);
  }
}
