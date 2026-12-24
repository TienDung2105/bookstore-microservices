package com.bookstore.api.internal;

import com.bookstore.api.common.*;
import com.bookstore.api.repository.BookRepository;
import java.math.BigDecimal;
import java.util.*;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/internal/catalog")
public class CatalogInternalController {
  private final BookRepository books;

  public CatalogInternalController(BookRepository books) {
    this.books = books;
  }

  @GetMapping("/books")
  @Transactional(readOnly = true)
  public List<BookSnapshot> books() {
    return books.findAll().stream()
        .map(
            b -> {
              var s = new BookSnapshot();
              org.springframework.beans.BeanUtils.copyProperties(b, s);
              s.setStock(b.getInitialStock());
              return s;
            })
        .toList();
  }

  public record Price(Long bookId, BigDecimal price, BigDecimal listPrice) {}

  @PostMapping("/price")
  @Transactional
  public void price(@RequestBody Price r) {
    if (r.price() == null
        || r.price().signum() < 0
        || r.listPrice() != null && r.listPrice().compareTo(r.price()) < 0)
      throw ApiException.badRequest("Giá không hợp lệ");
    var b =
        books.findById(r.bookId()).orElseThrow(() -> ApiException.notFound("Sách không tồn tại"));
    b.setPrice(r.price());
    b.setListPrice(r.listPrice());
    books.save(b);
  }
}
