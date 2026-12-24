package com.bookstore.api.feature.order;

import static org.assertj.core.api.Assertions.assertThat;

import com.bookstore.api.domain.entity.PromotionEntity;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.junit.jupiter.api.Test;

class OrderPricingTest {

    static final Instant NOW = Instant.parse("2026-11-03T03:00:00Z");

    static PromotionEntity promo(String type, String amount, String max, String minOrder) {
        PromotionEntity p = new PromotionEntity();
        p.setCode("SACH10");
        p.setName("Giảm 10%");
        p.setDiscountType(type);
        p.setAmount(new BigDecimal(amount));
        p.setMaxDiscount(max == null ? null : new BigDecimal(max));
        p.setMinOrder(new BigDecimal(minOrder));
        p.setStartsAt(NOW.minus(1, ChronoUnit.DAYS));
        p.setEndsAt(NOW.plus(1, ChronoUnit.DAYS));
        return p;
    }

    @Test
    void freeShippingFromThreshold() {
        assertThat(OrderPricing.shippingFee(new BigDecimal("299000"))).isEqualByComparingTo("30000");
        assertThat(OrderPricing.shippingFee(new BigDecimal("300000"))).isEqualByComparingTo("0");
    }

    @Test
    void percentDiscountIsCapped() {
        PromotionEntity p = promo("percent", "10", "25000", "0");
        assertThat(OrderPricing.discount(p, new BigDecimal("199000"))).isEqualByComparingTo("19900");
        assertThat(OrderPricing.discount(p, new BigDecimal("500000"))).isEqualByComparingTo("25000");
    }

    @Test
    void fixedDiscountNeverExceedsSubtotal() {
        assertThat(OrderPricing.discount(promo("fixed", "50000", null, "0"), new BigDecimal("40000"))).isEqualByComparingTo("40000");
    }

    @Test
    void rejectReasons() {
        PromotionEntity p = promo("fixed", "20000", null, "100000");
        assertThat(OrderPricing.rejectReason(p, new BigDecimal("150000"), NOW)).isNull();
        assertThat(OrderPricing.rejectReason(p, new BigDecimal("50000"), NOW)).contains("tối thiểu 100000");
        assertThat(OrderPricing.rejectReason(p, new BigDecimal("150000"), NOW.plus(2, ChronoUnit.DAYS))).contains("hết hạn");
        p.setUsageLimit(3);
        p.setUsedCount(3);
        assertThat(OrderPricing.rejectReason(p, new BigDecimal("150000"), NOW)).contains("hết lượt");
        p.setActive(false);
        assertThat(OrderPricing.rejectReason(p, new BigDecimal("150000"), NOW)).contains("tắt");
    }

    @Test
    void orderCodeIsPadded() {
        assertThat(OrderPricing.code(42L)).isEqualTo("NN000042");
    }
}
