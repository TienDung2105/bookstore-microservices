package com.bookstore.api.feature.catalogadmin;

import com.bookstore.api.common.ApiException;
import com.bookstore.api.common.PageResponse;
import com.bookstore.api.domain.entity.BookEntity;
import com.bookstore.api.domain.entity.CategoryEntity;
import com.bookstore.api.feature.catalogadmin.AdminCatalogDtos.AdminBook;
import com.bookstore.api.feature.catalogadmin.AdminCatalogDtos.AdminCategory;
import com.bookstore.api.feature.catalogadmin.AdminCatalogDtos.BookRequest;
import com.bookstore.api.feature.catalogadmin.AdminCatalogDtos.CategoryRequest;
import com.bookstore.api.feature.catalogadmin.AdminCatalogDtos.DeleteResult;
import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** UC13 Quản lý sách và UC14 Quản lý danh mục. */
@Service
public class AdminCatalogService {

  @org.springframework.beans.factory.annotation.Autowired
  private com.bookstore.api.common.ServiceHttp http;

  private final AdminBookRepository books;
  private final AdminCategoryRepository categories;

  public AdminCatalogService(AdminBookRepository books, AdminCategoryRepository categories) {
    this.books = books;
    this.categories = categories;
  }

  // ----- Sách -----

  @Transactional(readOnly = true)
  public PageResponse<AdminBook> searchBooks(
      String q, Long categoryId, String status, int page, int size) {
    String keyword = q == null || q.isBlank() ? null : q.trim();
    String statusFilter = status == null || status.isBlank() ? null : status.trim().toUpperCase();
    var result =
        books.search(
            keyword,
            categoryId,
            statusFilter,
            PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100)));
    return PageResponse.of(result, this::toBook);
  }

  @Transactional(readOnly = true)
  public AdminBook getBook(Long id) {
    return toBook(loadBook(id));
  }

  @Transactional
  public AdminBook createBook(BookRequest request) {
    BookEntity book = new BookEntity();
    apply(book, request);
    if (book.getIsbn() != null && books.existsByIsbn(book.getIsbn())) {
      throw ApiException.conflict("ISBN đã tồn tại");
    }
    var saved = books.saveAndFlush(book);
    http.post(
        "inventory",
        "/internal/inventory/set",
        java.util.Map.of("bookId", saved.getId(), "stock", request.stock()),
        Void.class);
    return toBook(saved);
  }

  @Transactional
  public AdminBook updateBook(Long id, BookRequest request) {
    BookEntity book = loadBook(id);
    apply(book, request);
    if (book.getIsbn() != null && books.existsByIsbnAndIdNot(book.getIsbn(), id)) {
      throw ApiException.conflict("ISBN đã tồn tại");
    }
    var saved = books.saveAndFlush(book);
    http.post(
        "inventory",
        "/internal/inventory/set",
        java.util.Map.of("bookId", saved.getId(), "stock", request.stock()),
        Void.class);
    return toBook(saved);
  }

  /** Luôn ngừng bán để các service khác còn giữ tham chiếu và lịch sử. */
  @Transactional
  public DeleteResult deleteBook(Long id) {
    BookEntity book = loadBook(id);
    book.setStatus("INACTIVE");
    books.save(book);
    return new DeleteResult(false, "INACTIVE");
  }

  private void apply(BookEntity book, BookRequest r) {
    if (r.listPrice() != null && r.listPrice().compareTo(r.price()) < 0) {
      throw ApiException.badRequest("Giá bìa phải lớn hơn hoặc bằng giá bán");
    }
    if (r.categoryId() != null && !categories.existsById(r.categoryId())) {
      throw ApiException.badRequest("Danh mục không tồn tại");
    }
    book.setIsbn(normalizeIsbn(r.isbn()));
    book.setTitle(r.title().trim());
    book.setAuthor(r.author().trim());
    book.setPublisher(nullToEmpty(r.publisher()));
    book.setPublishedYear(r.publishedYear());
    book.setDescription(nullToEmpty(r.description()));
    book.setImageUrl(nullToEmpty(r.imageUrl()));
    book.setPrice(r.price());
    book.setListPrice(r.listPrice());
    book.setInitialStock(r.stock());
    book.setPages(r.pages());
    book.setDimensions(nullToEmpty(r.dimensions()));
    book.setAgeGroup(nullToEmpty(r.ageGroup()));
    book.setCategoryId(r.categoryId());
    if (r.status() != null) {
      book.setStatus(r.status());
    }
    if ("ACTIVE".equals(book.getStatus()) && book.getCategoryId() == null) {
      throw ApiException.badRequest("Sách đang bán phải thuộc một danh mục");
    }
  }

  private BookEntity loadBook(Long id) {
    return books.findById(id).orElseThrow(() -> ApiException.notFound("Sách không tồn tại"));
  }

  AdminBook toBook(BookEntity b) {
    var stocks =
        http.get(
            "inventory",
            "/internal/inventory/stocks",
            com.bookstore.api.common.BookClient.Stock[].class);
    for (var stock : stocks) if (stock.bookId().equals(b.getId())) b.setStock(stock.stock());
    return new AdminBook(
        b.getId(),
        b.getIsbn(),
        b.getTitle(),
        b.getAuthor(),
        b.getPublisher(),
        b.getPublishedYear(),
        b.getDescription(),
        b.getImageUrl(),
        b.getPrice(),
        b.getListPrice(),
        b.getStock(),
        b.getPages(),
        b.getDimensions(),
        b.getAgeGroup(),
        b.getCategoryId(),
        b.getStatus(),
        b.getUpdatedAt());
  }

  // ----- Danh mục -----

  @Transactional(readOnly = true)
  public List<AdminCategory> listCategories() {
    return categories.findAllByOrderByNameAsc().stream().map(this::toCategory).toList();
  }

  @Transactional
  public AdminCategory createCategory(CategoryRequest request) {
    String name = request.name().trim();
    if (categories.existsByNameIgnoreCase(name)) {
      throw ApiException.conflict("Tên danh mục đã tồn tại");
    }
    CategoryEntity c = new CategoryEntity();
    c.setName(name);
    c.setSlug(uniqueSlug(name, null));
    c.setDescription(nullToEmpty(request.description()));
    c.setActive(request.active() == null || request.active());
    return toCategory(categories.save(c));
  }

  @Transactional
  public AdminCategory updateCategory(Long id, CategoryRequest request) {
    CategoryEntity c =
        categories.findById(id).orElseThrow(() -> ApiException.notFound("Danh mục không tồn tại"));
    String name = request.name().trim();
    if (categories.existsByNameIgnoreCaseAndIdNot(name, id)) {
      throw ApiException.conflict("Tên danh mục đã tồn tại");
    }
    if (!c.getName().equals(name)) {
      c.setSlug(uniqueSlug(name, id));
    }
    c.setName(name);
    c.setDescription(nullToEmpty(request.description()));
    if (request.active() != null) {
      c.setActive(request.active());
    }
    return toCategory(categories.save(c));
  }

  @Transactional
  public void deleteCategory(Long id) {
    CategoryEntity c =
        categories.findById(id).orElseThrow(() -> ApiException.notFound("Danh mục không tồn tại"));
    long count = books.countByCategoryId(id);
    if (count > 0) {
      throw ApiException.conflict(
          "Danh mục còn " + count + " sách, hãy chuyển sách sang danh mục khác trước khi xóa");
    }
    categories.delete(c);
  }

  private String uniqueSlug(String name, Long id) {
    String base = Slugs.of(name);
    String slug = base;
    for (int i = 2;
        id == null ? categories.existsBySlug(slug) : categories.existsBySlugAndIdNot(slug, id);
        i++) {
      slug = base + "-" + i;
    }
    return slug;
  }

  private AdminCategory toCategory(CategoryEntity c) {
    return new AdminCategory(
        c.getId(),
        c.getName(),
        c.getSlug(),
        c.getDescription(),
        c.isActive(),
        books.countByCategoryId(c.getId()));
  }

  /** Bỏ dấu gạch và khoảng trắng để "978-604-…" và "978604…" được coi là cùng một ISBN. */
  static String normalizeIsbn(String s) {
    if (s == null) {
      return null;
    }
    String digits = s.replaceAll("[\\s-]", "").toUpperCase();
    return digits.isEmpty() ? null : digits;
  }

  private static String nullToEmpty(String s) {
    return s == null ? "" : s.trim();
  }
}
