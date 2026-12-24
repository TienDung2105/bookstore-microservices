package com.bookstore.api.feature.inventory;

import com.bookstore.api.common.*;
import com.bookstore.api.feature.inventory.InventoryDtos.*;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class InventoryService {
  private final StockService stocks;
  private final BookClient books;
  private final ServiceHttp http;
  private final JdbcTemplate db;
  private final TransactionTemplate tx;

  public InventoryService(
      StockService stocks,
      BookClient books,
      ServiceHttp http,
      JdbcTemplate db,
      PlatformTransactionManager tm) {
    this.stocks = stocks;
    this.books = books;
    this.http = http;
    this.db = db;
    tx = new TransactionTemplate(tm);
  }

  private List<InventoryItem> all() {
    var metadata = books.raw();
    var byId = new HashMap<Long, BookClient.Stock>();
    stocks.stocks().forEach(s -> byId.put(s.bookId(), s));
    return metadata.stream()
        .filter(b -> !"INACTIVE".equals(b.getStatus()))
        .map(
            b -> {
              var s = byId.get(b.getId());
              int n = s == null ? 0 : s.stock(), threshold = s == null ? 5 : s.lowStockThreshold();
              return new InventoryItem(
                  b.getId(),
                  b.getIsbn(),
                  b.getTitle(),
                  b.getAuthor(),
                  b.getImageUrl(),
                  b.getPrice(),
                  b.getListPrice(),
                  n,
                  threshold,
                  b.getStatus(),
                  n == 0 ? "OUT" : n <= threshold ? "LOW" : "OK",
                  b.getUpdatedAt());
            })
        .sorted(Comparator.comparing(InventoryItem::stock).thenComparing(InventoryItem::title))
        .toList();
  }

  public PageResponse<InventoryItem> search(String q, String level, int page, int size) {
    if (level != null
        && !level.isBlank()
        && !List.of("LOW", "OUT", "OK", "ALL").contains(level.toUpperCase()))
      throw ApiException.badRequest("Bộ lọc tồn kho không hợp lệ");
    var result =
        all().stream()
            .filter(
                b ->
                    q == null
                        || q.isBlank()
                        || b.title().toLowerCase().contains(q.toLowerCase())
                        || q.equals(b.isbn()))
            .filter(
                b ->
                    level == null
                        || level.isBlank()
                        || "ALL".equalsIgnoreCase(level)
                        || b.level().equalsIgnoreCase(level))
            .toList();
    size = Math.min(100, Math.max(1, size));
    page = Math.max(0, page);
    int from = (int) Math.min((long) page * size, result.size());
    return new PageResponse<>(
        result.subList(from, Math.min(from + size, result.size())),
        page,
        size,
        result.size(),
        (result.size() + size - 1) / size,
        from + size >= result.size());
  }

  public InventorySummary summary() {
    var data = all();
    return new InventorySummary(
        data.size(),
        data.stream().mapToLong(InventoryItem::stock).sum(),
        data.stream().filter(b -> b.level().equals("LOW")).count(),
        data.stream().filter(b -> b.level().equals("OUT")).count());
  }

  public InventoryItem findByIsbn(String isbn) {
    return all().stream()
        .filter(b -> isbn.replace("-", "").equals(b.isbn()))
        .findFirst()
        .orElseThrow(() -> ApiException.notFound("Không tìm thấy ISBN"));
  }

  public InventoryItem update(Long id, UpdateInventoryRequest r) {
    if (r.stock() != null && r.adjustment() != null)
      throw ApiException.badRequest("Chỉ chọn stock hoặc adjustment");
    var book =
        books.raw().stream()
            .filter(b -> b.getId().equals(id))
            .findFirst()
            .orElseThrow(() -> ApiException.notFound("Sách không tồn tại"));
    if ("INACTIVE".equals(book.getStatus())) throw ApiException.badRequest("Sách đã ngừng kinh doanh");
    stocks.seed();
    // Validate before sending a price change to Catalog. Recheck under the stock row lock below.
    nextStock(db.queryForObject("select stock from stocks where book_id=?", Integer.class, id), r);
    if (r.price() != null || r.listPrice() != null)
      http.post(
          "catalog",
          "/internal/catalog/price",
          new Price(
              id,
              r.price() == null ? book.getPrice() : r.price(),
              r.listPrice() == null ? book.getListPrice() : r.listPrice()),
          Void.class);
    tx.executeWithoutResult(
        t -> {
          var current = db.queryForMap("select * from stocks where book_id=? for update", id);
          int next = nextStock(((Number) current.get("stock")).intValue(), r);
          stocks.set(id, next, r.lowStockThreshold());
        });
    return all().stream().filter(b -> b.id().equals(id)).findFirst().orElseThrow();
  }

  static int nextStock(int current, UpdateInventoryRequest request) {
    long next = request.stock() != null ? request.stock().longValue()
        : (long) current + (request.adjustment() == null ? 0 : request.adjustment());
    if (next < 0 || next > Integer.MAX_VALUE) throw ApiException.badRequest("Số lượng tồn kho không hợp lệ");
    return (int) next;
  }

  record Price(Long bookId, java.math.BigDecimal price, java.math.BigDecimal listPrice) {}
}
