package com.bookstore.api.feature.promotion;

import com.bookstore.api.common.ApiException;
import com.bookstore.api.common.PageResponse;
import com.bookstore.api.domain.entity.PromotionEntity;
import com.bookstore.api.feature.promotion.PromotionDtos.DeleteResult;
import com.bookstore.api.feature.promotion.PromotionDtos.PromotionRequest;
import com.bookstore.api.feature.promotion.PromotionDtos.PromotionResponse;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** UC17 Quản lý khuyến mãi: tạo, sửa, bật/tắt, xóa mã giảm giá. */
@Service
public class PromotionService {

  private static final List<String> STATES = List.of("RUNNING", "UPCOMING", "EXPIRED", "DISABLED", "EXHAUSTED");

  @org.springframework.beans.factory.annotation.Autowired
  private org.springframework.jdbc.core.JdbcTemplate usageDb;

  private final AdminPromotionRepository promotions;
  private final Clock clock;

  public PromotionService(AdminPromotionRepository promotions, Clock clock) {
    this.promotions = promotions;
    this.clock = clock;
  }

  @Transactional(readOnly = true)
  public PageResponse<PromotionResponse> search(String q, String state, int page, int size) {
    String keyword = q == null || q.isBlank() ? null : q.trim();
    String stateFilter = state == null || state.isBlank() ? null : state.trim().toUpperCase();
    if (stateFilter != null && !STATES.contains(stateFilter)) {
      throw ApiException.badRequest("Bộ lọc trạng thái không hợp lệ");
    }
    Instant now = clock.instant();
    var result =
        promotions.search(
            keyword,
            stateFilter,
            now,
            PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100)));
    return PageResponse.of(result, p -> toResponse(p, now));
  }

  @Transactional
  public PromotionResponse create(PromotionRequest r) {
    String code = r.code().trim().toUpperCase();
    if (promotions.existsByCodeIgnoreCase(code)) {
      throw ApiException.conflict("Mã " + code + " đã tồn tại");
    }
    PromotionEntity p = new PromotionEntity();
    apply(p, r, code);
    return toResponse(promotions.save(p), clock.instant());
  }

  @Transactional
  public PromotionResponse update(Long id, PromotionRequest r) {
    PromotionEntity p = load(id);
    String code = r.code().trim().toUpperCase();
    if (promotions.existsByCodeIgnoreCaseAndIdNot(code, id)) {
      throw ApiException.conflict("Mã " + code + " đã tồn tại");
    }
    if (p.getUsedCount() > 0 && !p.getCode().equalsIgnoreCase(code)) {
      throw ApiException.badRequest("Mã đã được dùng trong đơn hàng nên không thể đổi mã");
    }
    if (r.usageLimit() != null && r.usageLimit() < p.getUsedCount()) {
      throw ApiException.badRequest(
          "Số lượt không được nhỏ hơn số lượt đã dùng (" + p.getUsedCount() + ")");
    }
    apply(p, r, code);
    return toResponse(promotions.save(p), clock.instant());
  }

  /** Mã chưa dùng thì xóa hẳn; đã dùng thì chỉ tắt để giữ lịch sử đơn hàng. */
  @Transactional
  public DeleteResult delete(Long id) {
    PromotionEntity p = load(id);
    if (p.getUsedCount() > 0
        || usageDb != null
            && usageDb.queryForObject(
                    "select count(*) from promotion_uses where promotion_id=?", Long.class, id)
                > 0) {
      p.setActive(false);
      promotions.save(p);
      return new DeleteResult(false);
    }
    promotions.delete(p);
    return new DeleteResult(true);
  }

  private void apply(PromotionEntity p, PromotionRequest r, String code) {
    if (!r.endsAt().isAfter(r.startsAt())) {
      throw ApiException.badRequest("Ngày kết thúc phải sau ngày bắt đầu");
    }
    boolean percent = "percent".equals(r.discountType());
    if (percent && r.amount().compareTo(BigDecimal.valueOf(100)) > 0) {
      throw ApiException.badRequest("Giảm theo phần trăm tối đa 100%");
    }
    p.setCode(code);
    p.setName(r.name().trim());
    p.setDiscountType(r.discountType());
    p.setAmount(r.amount());
    p.setMaxDiscount(percent ? r.maxDiscount() : null);
    p.setMinOrder(r.minOrder() == null ? BigDecimal.ZERO : r.minOrder());
    p.setUsageLimit(r.usageLimit());
    p.setStartsAt(r.startsAt());
    p.setEndsAt(r.endsAt());
    if (r.active() != null) {
      p.setActive(r.active());
    }
  }

  private PromotionEntity load(Long id) {
    return promotions
        .lockById(id)
        .orElseThrow(() -> ApiException.notFound("Khuyến mãi không tồn tại"));
  }

  static String state(PromotionEntity p, Instant now) {
    if (!p.isActive()) return "DISABLED";
    if (now.isBefore(p.getStartsAt())) return "UPCOMING";
    if (!now.isBefore(p.getEndsAt())) return "EXPIRED";
    if (p.getUsageLimit() != null && p.getUsedCount() >= p.getUsageLimit()) return "EXHAUSTED";
    return "RUNNING";
  }

  static PromotionResponse toResponse(PromotionEntity p, Instant now) {
    return new PromotionResponse(
        p.getId(),
        p.getCode(),
        p.getName(),
        p.getDiscountType(),
        p.getAmount(),
        p.getMaxDiscount(),
        p.getMinOrder(),
        p.getUsageLimit(),
        p.getUsedCount(),
        p.getStartsAt(),
        p.getEndsAt(),
        p.isActive(),
        state(p, now));
  }
}
