package com.bookstore.api.common;

import java.util.*;
import org.springframework.stereotype.Component;

@Component
public class BookClient {
  private final ServiceHttp http;

  public BookClient(ServiceHttp http) {
    this.http = http;
  }

  public List<BookSnapshot> raw() {
    return Arrays.asList(http.get("catalog", "/internal/catalog/books", BookSnapshot[].class));
  }

  public List<BookSnapshot> all() {
    var books = raw();
    var stock = http.get("inventory", "/internal/inventory/stocks", Stock[].class);
    var map = new HashMap<Long, Integer>();
    for (var s : stock) map.put(s.bookId(), s.stock());
    books.forEach(b -> b.setStock(map.getOrDefault(b.getId(), 0)));
    return books;
  }

  public List<BookSnapshot> batch(Collection<Long> ids) {
    if (ids.isEmpty()) return List.of();
    return all().stream().filter(b -> ids.contains(b.getId())).toList();
  }

  public Optional<BookSnapshot> one(Long id) {
    return batch(List.of(id)).stream().findFirst();
  }

  public record Stock(Long bookId, int stock, int lowStockThreshold) {}
}
