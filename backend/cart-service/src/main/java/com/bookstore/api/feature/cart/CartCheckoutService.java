package com.bookstore.api.feature.cart;

import com.bookstore.api.common.*;
import com.bookstore.api.common.WorkflowDtos.*;
import com.bookstore.api.repository.CartItemRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CartCheckoutService {
  private final JdbcTemplate db;
  private final CartItemRepository items;
  private final ObjectMapper json;

  public CartCheckoutService(JdbcTemplate db, CartItemRepository items, ObjectMapper json) {
    this.db = db;
    this.items = items;
    this.json = json;
  }

  private void userLock(Long user) {
    db.update("insert into cart_users(user_id) values(?) on conflict do nothing", user);
    db.queryForList("select user_id from cart_users where user_id=? for update", user);
  }

  @Transactional
  public void editable(Long user) {
    userLock(user);
    if (!db.queryForList("select key from cart_checkouts where user_id=? and state='FROZEN'", user)
        .isEmpty()) throw ApiException.conflict("Giỏ hàng đang được xử lý đặt hàng");
  }

  @Transactional
  public CartSnapshot freeze(Long user, String key) {
    userLock(user);
    var existing = db.queryForList("select * from cart_checkouts where key=?", key);
    if (!existing.isEmpty()) {
      var old = existing.get(0);
      if (((Number) old.get("user_id")).longValue() != user || !"FROZEN".equals(old.get("state")))
        throw ApiException.conflict("Phiên giỏ hàng đã kết thúc");
      return new CartSnapshot(user, key, decode((String) old.get("payload")));
    }
    editable(user);
    var lines =
        items.findByUserIdOrderById(user).stream()
            .map(i -> new Quantity(i.getBookId(), i.getQuantity()))
            .toList();
    if (lines.isEmpty()) throw ApiException.badRequest("Giỏ hàng đang trống");
    db.update(
        "insert into cart_checkouts(key,user_id,payload,state) values(?,?,?,'FROZEN')",
        key,
        user,
        encode(lines));
    return new CartSnapshot(user, key, lines);
  }

  @Transactional
  public void finish(Long user, String key, boolean consume) {
    userLock(user);
    var existing = db.queryForList("select * from cart_checkouts where key=?", key);
    if (existing.isEmpty()) {
      db.update(
          "insert into cart_checkouts(key,user_id,payload,state) values(?,?,'[]','RELEASED')",
          key,
          user);
      return;
    }
    var session = existing.get(0);
    if (((Number) session.get("user_id")).longValue() != user)
      throw ApiException.forbidden("Không đúng chủ giỏ hàng");
    if (!"FROZEN".equals(session.get("state"))) return;
    if (consume) {
      items.deleteByUserId(user);
      items.flush();
    }
    db.update(
        "update cart_checkouts set state=? where key=?", consume ? "CONSUMED" : "RELEASED", key);
  }

  private String encode(Object v) {
    try {
      return json.writeValueAsString(v);
    } catch (Exception e) {
      throw new IllegalStateException(e);
    }
  }

  private List<Quantity> decode(String v) {
    try {
      return Arrays.asList(json.readValue(v, Quantity[].class));
    } catch (Exception e) {
      throw new IllegalStateException(e);
    }
  }
}
