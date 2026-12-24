package com.bookstore.api.feature.order;

import com.bookstore.api.common.*;
import com.bookstore.api.domain.entity.*;
import com.bookstore.api.feature.order.OrderDtos.*;
import com.bookstore.api.feature.orderadmin.OrderTransitions;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderStore {
  private final CustomerOrderRepository orders;
  private final JdbcTemplate db;

  public OrderStore(CustomerOrderRepository orders, JdbcTemplate db) {
    this.orders = orders;
    this.db = db;
  }

  @Transactional
  public Long create(String key, Long user, CheckoutRequest r, OrderPreview p) {
    var existing = db.queryForList("select id from orders where workflow_key=?", key);
    if (!existing.isEmpty()) return ((Number) existing.get(0).get("id")).longValue();
    var o = new OrderEntity();
    o.setUserId(user);
    o.setStatus("PENDING");
    o.setRecipientName(r.recipientName().trim());
    o.setRecipientPhone(r.recipientPhone());
    o.setShippingAddress(r.shippingAddress());
    o.setNote(r.note() == null ? "" : r.note());
    o.setSubtotal(p.subtotal());
    o.setDiscount(p.discount());
    o.setShippingFee(p.shippingFee());
    o.setTotal(p.total());
    o.setPromotionCode(p.promotion() == null ? null : p.promotion().code());
    for (var line : p.items()) {
      var i = new OrderItemEntity();
      i.setBookId(line.bookId());
      i.setBookTitle(line.title());
      i.setIsbn(line.isbn());
      i.setImageUrl(line.imageUrl() == null ? "" : line.imageUrl());
      i.setQuantity(line.quantity());
      i.setUnitPrice(line.unitPrice());
      i.setLineTotal(line.lineTotal());
      o.addItem(i);
    }
    var saved = orders.saveAndFlush(o);
    db.update("update orders set workflow_key=? where id=?", key, saved.getId());
    return saved.getId();
  }

  @Transactional
  public void beginCancel(Long id, boolean customer, String reason) {
    var o = orders.findById(id).orElseThrow();
    if ("CANCELLED".equals(o.getStatus())) return;
    if (customer
        ? !"PENDING".equals(o.getStatus())
        : !OrderTransitions.allowed(o.getStatus(), "CANCELLED"))
      throw ApiException.conflict("Không thể hủy đơn ở trạng thái này");
    var key = db.queryForObject("select workflow_key from orders where id=?", String.class, id);
    o.setStatus("CANCELLING");
    o.setCancelReason(reason == null || reason.isBlank() ? "Hủy đơn hàng" : reason.trim());
    orders.saveAndFlush(o);
    db.update("update checkout_attempts set state='CANCEL',updated_at=now() where key=?", key);
  }

  @Transactional
  public void finishCancel(Long id) {
    var o = orders.findById(id).orElseThrow();
    o.setStatus("CANCELLED");
    orders.save(o);
  }

  @Transactional
  public void change(Long id, String status) {
    var o = orders.findById(id).orElseThrow(() -> ApiException.notFound("Đơn không tồn tại"));
    if (!OrderTransitions.allowed(o.getStatus(), status))
      throw ApiException.conflict("Không thể chuyển trạng thái đơn");
    o.setStatus(status);
    orders.save(o);
  }

  @Transactional(readOnly = true)
  public OrderDetail detail(Long id) {
    return OrderService.toDetail(
        orders.findById(id).orElseThrow(() -> ApiException.notFound("Đơn không tồn tại")));
  }
}
