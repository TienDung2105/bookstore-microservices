package com.bookstore.api.feature.catalog;

import java.math.BigDecimal;
import java.util.List;

public final class CatalogDtos {

  private CatalogDtos() {}

  public record CategoryResponse(
      Long id, String name, String slug, String description, long bookCount) {}

  public record CollectionResponse(Long id, String name, String slug, String description) {}

  public record BookSummary(
      Long id,
      String title,
      String author,
      String imageUrl,
      BigDecimal price,
      BigDecimal listPrice,
      int stock,
      String status,
      Long categoryId,
      double averageRating,
      long reviewCount) {}

  public record BookDetail(
      Long id,
      String isbn,
      String title,
      String author,
      String publisher,
      Integer publishedYear,
      Integer pages,
      String dimensions,
      String description,
      String imageUrl,
      BigDecimal price,
      BigDecimal listPrice,
      int stock,
      String ageGroup,
      String status,
      Long categoryId,
      String categoryName,
      double averageRating,
      long reviewCount,
      List<BookSummary> sameAuthor) {}
}
