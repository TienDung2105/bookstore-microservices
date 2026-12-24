package com.bookstore.api.feature.catalog;

import com.bookstore.api.common.ApiException;
import com.bookstore.api.common.PageResponse;
import com.bookstore.api.domain.entity.BookEntity;
import com.bookstore.api.domain.entity.CategoryEntity;
import com.bookstore.api.feature.catalog.CatalogDtos.BookDetail;
import com.bookstore.api.feature.catalog.CatalogDtos.BookSummary;
import com.bookstore.api.feature.catalog.CatalogDtos.CategoryResponse;
import com.bookstore.api.feature.catalog.CatalogDtos.CollectionResponse;
import com.bookstore.api.repository.BookRepository;
import com.bookstore.api.repository.CategoryRepository;
import com.bookstore.api.repository.CollectionRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * UC01 Tìm kiếm, UC02 Xem chi tiết, UC03 Xem danh mục. Chỉ hiển thị sách ACTIVE và danh mục đang
 * bật.
 */
@Service
public class CatalogService {

  @org.springframework.beans.factory.annotation.Autowired
  private com.bookstore.api.common.ServiceHttp http;

  static final int MAX_PAGE_SIZE = 50;

  private final BookRepository books;
  private final CategoryRepository categories;
  private final CollectionRepository collections;
  private final BookRatingProjectionRepository ratings;

  public CatalogService(
      BookRepository books,
      CategoryRepository categories,
      CollectionRepository collections,
      BookRatingProjectionRepository ratings) {
    this.books = books;
    this.categories = categories;
    this.collections = collections;
    this.ratings = ratings;
  }

  @Transactional(readOnly = true)
  public List<CategoryResponse> categories() {
    return categories.findByActiveTrueOrderByNameAsc().stream()
        .map(
            c ->
                new CategoryResponse(
                    c.getId(),
                    c.getName(),
                    c.getSlug(),
                    c.getDescription(),
                    ratings.countActiveInCategory(c.getId())))
        .toList();
  }

  @Transactional(readOnly = true)
  public List<CollectionResponse> collections() {
    return collections.findByActiveTrue(PageRequest.of(0, 20)).stream()
        .map(c -> new CollectionResponse(c.getId(), c.getName(), c.getSlug(), c.getDescription()))
        .toList();
  }

  @Transactional(readOnly = true)
  public PageResponse<BookSummary> search(
      String q,
      Long categoryId,
      BigDecimal minPrice,
      BigDecimal maxPrice,
      boolean inStock,
      String sort,
      int page,
      int size) {
    if (minPrice != null && maxPrice != null && minPrice.compareTo(maxPrice) > 0) {
      throw ApiException.badRequest("Giá từ phải nhỏ hơn hoặc bằng giá đến");
    }
    String keyword = q == null || q.isBlank() ? null : q.trim().replaceAll("\\s+", " ");
    Page<BookEntity> result;
    if (inStock) {
      var requested = pageable(page, size, sort);
      var all =
          books
              .search(
                  keyword,
                  categoryId,
                  null,
                  minPrice,
                  maxPrice,
                  false,
                  org.springframework.data.domain.Pageable.unpaged(requested.getSort()))
              .getContent();
      hydrate(all);
      var available = all.stream().filter(b -> b.getStock() > 0).toList();
      int start = (int) Math.min(requested.getOffset(), available.size());
      result =
          new org.springframework.data.domain.PageImpl<>(
              available.subList(start, Math.min(start + requested.getPageSize(), available.size())),
              requested,
              available.size());
    } else
      result =
          books.search(
              keyword, categoryId, null, minPrice, maxPrice, false, pageable(page, size, sort));
    return toPage(result);
  }

  @Transactional(readOnly = true)
  public PageResponse<BookSummary> collectionBooks(Long collectionId, int page, int size) {
    if (!collections.existsById(collectionId)) {
      throw ApiException.notFound("Bộ sưu tập không tồn tại");
    }
    return toPage(
        books.findByStatusAndCollections_Id(
            "ACTIVE", collectionId, pageable(page, size, "newest")));
  }

  @Transactional(readOnly = true)
  public BookDetail detail(Long id) {
    BookEntity book =
        books
            .findById(id)
            .filter(b -> "ACTIVE".equals(b.getStatus()) || "INACTIVE".equals(b.getStatus()))
            .orElseThrow(() -> ApiException.notFound("Sách không tồn tại hoặc đã ngừng hiển thị"));
    String categoryName =
        book.getCategoryId() == null
            ? ""
            : categories.findById(book.getCategoryId()).map(CategoryEntity::getName).orElse("");
    List<BookEntity> sameAuthor =
        book.getAuthor().isBlank()
            ? List.of()
            : books
                .search(book.getAuthor(), null, null, null, null, false, PageRequest.of(0, 7))
                .getContent()
                .stream()
                .filter(
                    b ->
                        !b.getId().equals(book.getId())
                            && b.getAuthor().equalsIgnoreCase(book.getAuthor()))
                .limit(6)
                .toList();
    List<BookEntity> all = new java.util.ArrayList<>(sameAuthor);
    all.add(book);
    Map<Long, BookRatingProjectionRepository.RatingRow> rating = ratingsOf(all);
    var own = rating.get(book.getId());
    return new BookDetail(
        book.getId(),
        book.getIsbn(),
        book.getTitle(),
        book.getAuthor(),
        book.getPublisher(),
        book.getPublishedYear(),
        book.getPages(),
        book.getDimensions(),
        book.getDescription(),
        book.getImageUrl(),
        book.getPrice(),
        book.getListPrice(),
        book.getStock(),
        book.getAgeGroup(),
        book.getStatus(),
        book.getCategoryId(),
        categoryName,
        own == null ? 0 : round(own.getAverage()),
        own == null ? 0 : own.getTotal(),
        sameAuthor.stream().map(b -> toSummary(b, rating)).toList());
  }

  static Pageable pageable(int page, int size, String sort) {
    Sort order =
        switch (sort == null ? "" : sort) {
          case "price_asc" -> Sort.by("price").ascending();
          case "price_desc" -> Sort.by("price").descending();
          case "title" -> Sort.by("title").ascending();
          default -> Sort.by("createdAt").descending();
        };
    return PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), MAX_PAGE_SIZE), order);
  }

  private PageResponse<BookSummary> toPage(Page<BookEntity> page) {
    Map<Long, BookRatingProjectionRepository.RatingRow> rating = ratingsOf(page.getContent());
    return PageResponse.of(page, b -> toSummary(b, rating));
  }

  private Map<Long, BookRatingProjectionRepository.RatingRow> ratingsOf(List<BookEntity> list) {
    hydrate(list);
    if (list.isEmpty()) {
      return Map.of();
    }
    return ratings.ratings(list.stream().map(BookEntity::getId).toList()).stream()
        .collect(
            Collectors.toMap(
                BookRatingProjectionRepository.RatingRow::getBookId, Function.identity()));
  }

  private static BookSummary toSummary(
      BookEntity b, Map<Long, BookRatingProjectionRepository.RatingRow> rating) {
    var r = rating.get(b.getId());
    return new BookSummary(
        b.getId(),
        b.getTitle(),
        b.getAuthor(),
        b.getImageUrl(),
        b.getPrice(),
        b.getListPrice(),
        b.getStock(),
        b.getStatus(),
        b.getCategoryId(),
        r == null ? 0 : round(r.getAverage()),
        r == null ? 0 : r.getTotal());
  }

  private void hydrate(List<BookEntity> books) {
    var stocks =
        http.get(
            "inventory",
            "/internal/inventory/stocks",
            com.bookstore.api.common.BookClient.Stock[].class);
    var byId = new java.util.HashMap<Long, Integer>();
    for (var stock : stocks) byId.put(stock.bookId(), stock.stock());
    books.forEach(b -> b.setStock(byId.getOrDefault(b.getId(), 0)));
  }

  private static double round(Double value) {
    return value == null ? 0 : Math.round(value * 10) / 10.0;
  }
}
