package com.bookstore.api.feature.promotion;

import com.bookstore.api.common.*;
import com.bookstore.api.common.WorkflowDtos.*;
import com.bookstore.api.feature.order.OrderPricing;
import com.bookstore.api.repository.PromotionRepository;
import java.math.BigDecimal;
import java.time.Clock;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PromotionUsageService {
  private final PromotionRepository promotions;
  private final JdbcTemplate db;
  private final Clock clock;

  public PromotionUsageService(PromotionRepository promotions, JdbcTemplate db, Clock clock) {
    this.promotions = promotions;
    this.db = db;
    this.clock = clock;
  }

  public Discount quote(String code, BigDecimal subtotal) {
    if (code == null || code.isBlank())
      return new Discount(null, null, BigDecimal.ZERO, true, "Không dùng mã");
    var p = promotions.findByCodeIgnoreCase(code.trim()).orElse(null);
    if (p == null)
      return new Discount(code, null, BigDecimal.ZERO, false, "Mã khuyến mãi không tồn tại");
    String reason = OrderPricing.rejectReason(p, subtotal, clock.instant());
    return new Discount(
        p.getCode(),
        p.getName(),
        reason == null ? OrderPricing.discount(p, subtotal) : BigDecimal.ZERO,
        reason == null,
        reason == null ? "Đã áp dụng mã" : reason);
  }

  private void lock(String key) {
    db.queryForList("select pg_advisory_xact_lock(hashtextextended(?,0))", key);
  }

  @Transactional
  public Discount reserve(PromotionUse r) {
    lock(r.key());
    var old = db.queryForList("select * from promotion_uses where key=?", r.key());
    if (!old.isEmpty()) {
      var use = old.get(0);
      if (!"RESERVED".equals(use.get("state"))
          || !r.code().equalsIgnoreCase((String) use.get("code"))
          || r.subtotal().compareTo((BigDecimal) use.get("subtotal")) != 0)
        throw ApiException.conflict("Yêu cầu dùng mã đã hủy hoặc khác nội dung");
      return new Discount(
          (String) use.get("code"),
          null,
          (BigDecimal) use.get("discount"),
          true,
          "Đã giữ lượt dùng mã");
    }
    var p =
        promotions
            .findByCodeForUpdate(r.code())
            .orElseThrow(() -> ApiException.badRequest("Mã không tồn tại"));
    String reason = OrderPricing.rejectReason(p, r.subtotal(), clock.instant());
    if (reason != null) throw ApiException.badRequest(reason);
    var discount = OrderPricing.discount(p, r.subtotal());
    p.setUsedCount(p.getUsedCount() + 1);
    promotions.saveAndFlush(p);
    db.update(
        "insert into promotion_uses(key,promotion_id,code,subtotal,discount,state)"
            + " values(?,?,?,?,?,'RESERVED')",
        r.key(),
        p.getId(),
        p.getCode(),
        r.subtotal(),
        discount);
    return new Discount(p.getCode(), p.getName(), discount, true, "Đã giữ lượt dùng mã");
  }

  @Transactional
  public void release(String key) {
    lock(key);
    var old = db.queryForList("select * from promotion_uses where key=?", key);
    if (old.isEmpty()) {
      db.update("insert into promotion_uses(key,state) values(?,'RELEASED')", key);
      return;
    }
    var use = old.get(0);
    if ("RELEASED".equals(use.get("state"))) return;
    var p =
        promotions.findByIdForUpdate(((Number) use.get("promotion_id")).longValue()).orElseThrow();
    p.setUsedCount(Math.max(0, p.getUsedCount() - 1));
    promotions.save(p);
    db.update("update promotion_uses set state='RELEASED' where key=?", key);
  }
}
