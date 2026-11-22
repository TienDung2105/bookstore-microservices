package com.bookstore.api.feature.inventory;

import com.bookstore.api.common.*;
import com.bookstore.api.common.WorkflowDtos.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StockService {
  private final JdbcTemplate db;
  private final BookClient books;
  private final ObjectMapper json;
  private volatile boolean initialized;

  public StockService(JdbcTemplate db, BookClient books, ObjectMapper json) {
    this.db = db;
    this.books = books;
    this.json = json;
  }

  public void seed() {
    for (var b : books.raw())
      db.update(
          "insert into stocks(book_id,stock) values(?,?) on conflict do nothing",
          b.getId(),
          b.getStock());
  }

  public List<BookClient.Stock> stocks() {
    return db.query(
        "select * from stocks order by book_id",
        (r, n) ->
            new BookClient.Stock(
                r.getLong("book_id"), r.getInt("stock"), r.getInt("low_stock_threshold")));
  }

  public boolean initialized() { return initialized; }

  @org.springframework.scheduling.annotation.Scheduled(fixedDelay = 15000, initialDelay = 1000)
  public void initializeSeeds() {
    try {
      seed();
      initialized = true;
    } catch (ApiException ignored) {
      // Catalog may still be starting. Retry without blocking reads of current inventory.
    }
  }

  @Transactional
  public void set(Long id, int amount, Integer threshold) {
    if (amount < 0 || threshold != null && threshold < 0)
      throw ApiException.badRequest("Tồn kho không hợp lệ");
    db.update(
        "insert into stocks(book_id,stock,low_stock_threshold) values(?,?,?) on conflict(book_id)"
            + " do update set"
            + " stock=excluded.stock,low_stock_threshold=coalesce(?,stocks.low_stock_threshold)",
        id,
        amount,
        threshold == null ? 5 : threshold,
        threshold);
  }

  private void lock(String key) {
    db.queryForList("select pg_advisory_xact_lock(hashtextextended(?,0))", key);
  }

  @Transactional
  public void reserve(StockRequest r) {
    if (r.key() == null || r.key().isBlank() || r.items() == null || r.items().isEmpty())
      throw ApiException.badRequest("Thiếu thông tin giữ hàng");
    var sorted = r.items().stream().sorted(Comparator.comparing(Quantity::bookId)).toList();
    if (sorted.stream().map(Quantity::bookId).distinct().count() != sorted.size()
        || sorted.stream().anyMatch(q -> q.quantity() < 1 || q.quantity() > 99))
      throw ApiException.badRequest("Số lượng không hợp lệ");
    lock(r.key());
    String payload = serialize(sorted);
    var old = db.queryForList("select * from stock_reservations where key=?", r.key());
    if (!old.isEmpty()) {
      if (!"RESERVED".equals(old.get(0).get("state")) || !payload.equals(old.get(0).get("payload")))
        throw ApiException.conflict("Yêu cầu giữ hàng đã hủy hoặc khác nội dung");
      return;
    }
    for (var q : sorted) {
      if (db.update(
              "update stocks set stock=stock-? where book_id=? and stock>=?",
              q.quantity(),
              q.bookId(),
              q.quantity())
          != 1) throw ApiException.conflict("Không đủ tồn kho cho sách " + q.bookId());
    }
    db.update(
        "insert into stock_reservations(key,payload,state) values(?,?,'RESERVED')",
        r.key(),
        payload);
  }

  @Transactional
  public void release(String key) {
    lock(key);
    var old = db.queryForList("select * from stock_reservations where key=?", key);
    if (old.isEmpty()) {
      db.update("insert into stock_reservations(key,payload,state) values(?,'[]','RELEASED')", key);
      return;
    }
    if ("RELEASED".equals(old.get(0).get("state"))) return;
    try {
      for (var q : json.readValue((String) old.get(0).get("payload"), Quantity[].class))
        db.update("update stocks set stock=stock+? where book_id=?", q.quantity(), q.bookId());
    } catch (Exception e) {
      throw new IllegalStateException(e);
    }
    db.update("update stock_reservations set state='RELEASED' where key=?", key);
  }

  String serialize(Object value) {
    try {
      return json.writeValueAsString(value);
    } catch (Exception e) {
      throw new IllegalStateException(e);
    }
  }
}
