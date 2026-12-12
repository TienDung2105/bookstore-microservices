package com.bookstore.api.feature.order;

import com.bookstore.api.domain.entity.PromotionEntity;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;

/** Quy tắc tính tiền của đơn hàng: phí giao hàng và giảm giá theo mã khuyến mãi. */
final class OrderPricing {

    static final BigDecimal SHIPPING_FEE = new BigDecimal("30000");
    static final BigDecimal FREE_SHIPPING_FROM = new BigDecimal("300000");

    private OrderPricing() { }

    static BigDecimal shippingFee(BigDecimal subtotal) {
        return subtotal.signum() == 0 || subtotal.compareTo(FREE_SHIPPING_FROM) >= 0 ? BigDecimal.ZERO : SHIPPING_FEE;
    }

    /** Trả về lý do không áp dụng được, hoặc null nếu mã hợp lệ cho đơn này. */
    static String rejectReason(PromotionEntity p, BigDecimal subtotal, Instant now) {
        if (!p.isActive()) return "Mã khuyến mãi đã bị tắt";
        if (now.isBefore(p.getStartsAt())) return "Mã khuyến mãi chưa đến thời gian áp dụng";
        if (!now.isBefore(p.getEndsAt())) return "Mã khuyến mãi đã hết hạn";
        if (p.getUsageLimit() != null && p.getUsedCount() >= p.getUsageLimit()) return "Mã khuyến mãi đã hết lượt sử dụng";
        if (subtotal.compareTo(p.getMinOrder()) < 0) {
            return "Đơn hàng cần tối thiểu " + p.getMinOrder().setScale(0, RoundingMode.DOWN).toPlainString() + "đ để dùng mã này";
        }
        return null;
    }

    static BigDecimal discount(PromotionEntity p, BigDecimal subtotal) {
        BigDecimal value = "percent".equalsIgnoreCase(p.getDiscountType())
                ? subtotal.multiply(p.getAmount()).divide(BigDecimal.valueOf(100), 0, RoundingMode.DOWN)
                : p.getAmount();
        if (p.getMaxDiscount() != null && value.compareTo(p.getMaxDiscount()) > 0) {
            value = p.getMaxDiscount();
        }
        return value.min(subtotal).max(BigDecimal.ZERO);
    }

    static String code(Long id) {
        return "NN" + String.format("%06d", id);
    }
}
