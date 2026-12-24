package com.bookstore.api.feature.order;

import com.bookstore.api.common.*;
import com.bookstore.api.common.WorkflowDtos.*;
import com.bookstore.api.feature.order.OrderDtos.*;
import com.bookstore.api.internal.IdentityClient;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.sql.Connection;
import java.util.*;
import java.util.function.Supplier;
import javax.sql.DataSource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
public class OrderWorkflow {
  private final ServiceHttp http;
  private final BookClient books;
  private final IdentityClient identity;
  private final JdbcTemplate db;
  private final DataSource ds;
  private final ObjectMapper json;
  private final OrderStore store;
  // Each coordinator holds one advisory-lock connection while its SQL transactions use another.
  private final java.util.concurrent.Semaphore coordinators = new java.util.concurrent.Semaphore(2);

  public OrderWorkflow(
      ServiceHttp http,
      BookClient books,
      IdentityClient identity,
      JdbcTemplate db,
      DataSource ds,
      ObjectMapper json,
      OrderStore store) {
    this.http = http;
    this.books = books;
    this.identity = identity;
    this.db = db;
    this.ds = ds;
    this.json = json;
    this.store = store;
  }

  public <T> T lock(Long user, Supplier<T> work) {
    if (!coordinators.tryAcquire()) {
      throw ApiException.conflict("Hệ thống đang xử lý các đơn khác, vui lòng thử lại");
    }
    try (Connection c = ds.getConnection()) {
      String name = "checkout-user:" + user;
      boolean locked;
      try (var q = c.prepareStatement("select pg_try_advisory_lock(hashtextextended(?,0))")) {
        q.setString(1, name);
        try (var r = q.executeQuery()) {
          r.next();
          locked = r.getBoolean(1);
        }
      }
      if (!locked) throw ApiException.conflict("Đơn hàng đang được xử lý, vui lòng thử lại");
      try {
        return work.get();
      } finally {
        try (var q = c.prepareStatement("select pg_advisory_unlock(hashtextextended(?,0))")) {
          q.setString(1, name);
          q.execute();
        }
      }
    } catch (java.sql.SQLException e) {
      throw new IllegalStateException(e);
    } finally {
      coordinators.release();
    }
  }

  public OrderPreview preview(Long user, String code) {
    var cart = http.get("cart", "/internal/cart/" + user, Quantity[].class);
    return calculate(user, Arrays.asList(cart), code, false, null);
  }

  private OrderPreview calculate(
      Long user, List<Quantity> cart, String code, boolean strict, String key) {
    var meta = books.batch(cart.stream().map(Quantity::bookId).toList());
    var byId = new HashMap<Long, BookSnapshot>();
    meta.forEach(b -> byId.put(b.getId(), b));
    var lines = new ArrayList<LineItem>();
    var problems = new ArrayList<String>();
    if (cart.isEmpty()) problems.add("Giỏ hàng đang trống");
    for (var q : cart) {
      var b = byId.get(q.bookId());
      if (b == null || !"ACTIVE".equals(b.getStatus()) || b.getStock() < q.quantity()) {
        problems.add("Sách " + q.bookId() + " ngừng bán hoặc không đủ tồn kho");
        continue;
      }
      lines.add(
          new LineItem(
              b.getId(),
              b.getTitle(),
              b.getIsbn(),
              b.getImageUrl(),
              b.getPrice(),
              q.quantity(),
              b.getPrice().multiply(BigDecimal.valueOf(q.quantity()))));
    }
    if (strict && !problems.isEmpty()) throw ApiException.conflict(String.join(". ", problems));
    var subtotal = lines.stream().map(LineItem::lineTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
    var discount = BigDecimal.ZERO;
    PromotionResult promo = null;
    code = code == null || code.isBlank() ? null : code.trim().toUpperCase();
    if (strict)
      http.post(
          "inventory", "/internal/inventory/reserve", new StockRequest(key, cart), Void.class);
    if (code != null) {
      var d =
          http.post(
              "promotion",
              strict ? "/internal/promotions/reserve" : "/internal/promotions/quote",
              new PromotionUse(key, code, subtotal),
              Discount.class);
      if (strict && !d.applied()) throw ApiException.badRequest(d.message());
      discount = d.discount();
      promo = new PromotionResult(d.code(), d.name(), d.applied(), d.message());
    }
    var ship =
        subtotal.signum() == 0 || subtotal.compareTo(BigDecimal.valueOf(300000)) >= 0
            ? BigDecimal.ZERO
            : BigDecimal.valueOf(30000);
    var account =
        identity
            .account(user)
            .orElseThrow(() -> ApiException.unauthorized("Tài khoản không tồn tại"));
    return new OrderPreview(
        lines,
        subtotal,
        discount,
        ship,
        subtotal.subtract(discount).add(ship),
        promo,
        account.fullName(),
        account.phone(),
        account.address(),
        problems);
  }

  public OrderDetail checkout(Long user, CheckoutRequest request, String clientKey) {
    if (clientKey == null || !clientKey.matches("[A-Za-z0-9_-]{1,80}"))
      throw ApiException.badRequest(
          "Idempotency-Key gồm tối đa 80 ký tự chữ, số, gạch ngang hoặc gạch dưới");
    final String key = user + ":" + clientKey;
    return lock(
        user,
        () -> {
          for (var active :
              db.queryForList(
                  "select key from checkout_attempts where user_id=? and state<>'DONE' and key<>?",
                  user,
                  key)) recover((String) active.get("key"));
          if (!db.queryForList(
                  "select key from checkout_attempts where user_id=? and state<>'DONE' and"
                      + " state<>'ABORT' and key<>?",
                  user,
                  key)
              .isEmpty()) throw ApiException.conflict("Đơn trước đang phục hồi");
          String payload = encode(request);
          db.update(
              "insert into checkout_attempts(key,user_id,request,state) values(?,?,?,'PREPARING')"
                  + " on conflict do nothing",
              key,
              user,
              payload);
          var attempt = attempt(key);
          if (!payload.equals(attempt.get("request")))
            throw ApiException.conflict("Idempotency-Key đã dùng cho nội dung khác");
          String state = (String) attempt.get("state");
          if ("DONE".equals(state)) {
            if (attempt.get("order_id") == null)
              throw ApiException.conflict("Lần đặt hàng đã thất bại, hãy xem lại đơn");
            return store.detail(((Number) attempt.get("order_id")).longValue());
          }
          if ("COMMIT".equals(state)) {
            forward(key);
            return store.detail(orderId(key));
          }
          if ("CANCEL".equals(state)) {
            recover(key);
            return store.detail(orderId(key));
          }
          if ("ABORT".equals(state)) {
            abort(key);
            throw ApiException.conflict("Lần đặt hàng đã bị hủy, vui lòng xem lại giỏ hàng");
          }
          try {
            var cart =
                http.post(
                    "cart",
                    "/internal/cart/freeze",
                    Map.of("userId", user, "key", key),
                    CartSnapshot.class);
            var preview = calculate(user, cart.items(), request.promotionCode(), true, key);
            if (request.expectedTotal() != null
                && request.expectedTotal().compareTo(preview.total()) != 0)
              throw ApiException.conflict("Tổng tiền đã thay đổi. Vui lòng xem lại đơn");
            db.update(
                "update checkout_attempts set state='COMMIT',snapshot=?,updated_at=now() where"
                    + " key=?",
                encode(preview),
                key);
          } catch (RuntimeException error) {
            db.update(
                "update checkout_attempts set state='ABORT',reason=?,updated_at=now() where key=?",
                error.getMessage(),
                key);
            try {
              abort(key);
            } catch (RuntimeException ignored) {
            }
            throw error;
          }
          forward(key);
          return store.detail(orderId(key));
        });
  }

  private Map<String, Object> attempt(String key) {
    return db.queryForMap("select * from checkout_attempts where key=?", key);
  }

  private long orderId(String key) {
    return ((Number) attempt(key).get("order_id")).longValue();
  }

  private void forward(String key) {
    var a = attempt(key);
    Long user = ((Number) a.get("user_id")).longValue();
    Long id =
        store.create(
            key,
            user,
            decode((String) a.get("request"), CheckoutRequest.class),
            decode((String) a.get("snapshot"), OrderPreview.class));
    db.update("update checkout_attempts set order_id=? where key=?", id, key);
    http.post("cart", "/internal/cart/consume", Map.of("key", key, "userId", user), Void.class);
    db.update("update checkout_attempts set state='DONE',updated_at=now() where key=?", key);
  }

  private void abort(String key) {
    var a = attempt(key);
    RuntimeException failure = null;
    for (String svc : List.of("inventory", "promotion", "cart")) {
      try {
        http.post(
            svc,
            "/internal/" + (svc.equals("promotion") ? "promotions" : svc) + "/release",
            Map.of("key", key, "userId", ((Number) a.get("user_id")).longValue()),
            Void.class);
      } catch (RuntimeException e) {
        failure = e;
      }
    }
    if (failure != null) throw failure;
    db.update("update checkout_attempts set state='DONE',updated_at=now() where key=?", key);
  }

  public OrderDetail cancel(Long user, Long id, String reason, boolean customer) {
    var detail = store.detail(id);
    if (customer
        && !Objects.equals(
            user, db.queryForObject("select user_id from orders where id=?", Long.class, id)))
      throw ApiException.notFound("Đơn không tồn tại");
    Long owner = db.queryForObject("select user_id from orders where id=?", Long.class, id);
    return lock(
        owner,
        () -> {
          String key =
              db.queryForObject("select workflow_key from orders where id=?", String.class, id);
          if ("COMMIT".equals(attempt(key).get("state"))) forward(key);
          if (!"CANCELLED".equals(store.detail(id).status())
              && !"CANCELLING".equals(store.detail(id).status()))
            store.beginCancel(id, customer, reason);
          if ("CANCEL".equals(attempt(key).get("state"))) recover(key);
          return store.detail(id);
        });
  }

  public void change(Long id, String status) {
    var user = db.queryForObject("select user_id from orders where id=?", Long.class, id);
    lock(
        user,
        () -> {
          store.change(id, status.trim().toUpperCase());
          return null;
        });
  }

  private void recover(String key) {
    var a = attempt(key);
    String state = (String) a.get("state");
    switch (state) {
      case "PREPARING" -> {
        db.update("update checkout_attempts set state='ABORT' where key=?", key);
        abort(key);
      }
      case "ABORT" -> abort(key);
      case "COMMIT" -> forward(key);
      case "CANCEL" -> {
        http.post("inventory", "/internal/inventory/release", new Key(key), Void.class);
        http.post("promotion", "/internal/promotions/release", new Key(key), Void.class);
        store.finishCancel(orderId(key));
        db.update("update checkout_attempts set state='DONE',updated_at=now() where key=?", key);
      }
      default -> {}
    }
  }

  @Scheduled(fixedDelay = 5000, initialDelay = 15000)
  public void recover() {
    for (var a :
        db.queryForList(
            "select key,user_id from checkout_attempts where state<>'DONE' order by updated_at"
                + " limit 50")) {
      try {
        lock(
            ((Number) a.get("user_id")).longValue(),
            () -> {
              recover((String) a.get("key"));
              return null;
            });
      } catch (RuntimeException ignored) {
        /* Durable journal retries on the next tick; no compensation is discarded. */
      }
    }
  }

  private String encode(Object value) {
    try {
      return json.writeValueAsString(value);
    } catch (Exception e) {
      throw new IllegalStateException(e);
    }
  }

  private <T> T decode(String value, Class<T> type) {
    try {
      return json.readValue(value, type);
    } catch (Exception e) {
      throw new IllegalStateException(e);
    }
  }
}
