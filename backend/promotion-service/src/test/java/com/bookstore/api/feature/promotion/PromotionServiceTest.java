package com.bookstore.api.feature.promotion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.bookstore.api.common.ApiException;
import com.bookstore.api.domain.entity.PromotionEntity;
import com.bookstore.api.feature.promotion.PromotionDtos.PromotionRequest;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PromotionServiceTest {

  static final Instant NOW = Instant.parse("2026-11-03T03:00:00Z");

  @Mock AdminPromotionRepository promotions;
  PromotionService service;

  @BeforeEach
  void setUp() {
    service = new PromotionService(promotions, Clock.fixed(NOW, ZoneOffset.UTC));
    when(promotions.save(any())).thenAnswer(inv -> inv.getArgument(0));
  }

  private PromotionRequest request(
      String code, String type, String amount, Instant start, Instant end) {
    return new PromotionRequest(
        code,
        "Hội sách tháng 11",
        type,
        new BigDecimal(amount),
        new BigDecimal("50000"),
        null,
        100,
        start,
        end,
        null);
  }

  @Test
  void exhaustedFilterIsAccepted() {
    when(promotions.search(
            org.mockito.ArgumentMatchers.isNull(),
            org.mockito.ArgumentMatchers.eq("EXHAUSTED"),
            org.mockito.ArgumentMatchers.eq(NOW),
            any()))
        .thenReturn(org.springframework.data.domain.Page.empty());
    assertThat(service.search(null, "EXHAUSTED", 0, 20).totalElements()).isZero();
  }

  @Test
  void createNormalizesCodeAndDropsMaxForFixed() {
    var p =
        service.create(request("hoisach11", "fixed", "20000", NOW, NOW.plus(7, ChronoUnit.DAYS)));
    assertThat(p.code()).isEqualTo("HOISACH11");
    assertThat(p.maxDiscount()).isNull();
    assertThat(p.minOrder()).isEqualByComparingTo("0");
    assertThat(p.state()).isEqualTo("RUNNING");
  }

  @Test
  void rejectsInvalidRanges() {
    assertThatThrownBy(
            () ->
                service.create(request("A11", "percent", "120", NOW, NOW.plus(1, ChronoUnit.DAYS))))
        .hasMessageContaining("100%");
    assertThatThrownBy(() -> service.create(request("A12", "fixed", "1000", NOW, NOW)))
        .hasMessageContaining("Ngày kết thúc");
  }

  @Test
  void duplicateCodeIsRejected() {
    when(promotions.existsByCodeIgnoreCase("SALE")).thenReturn(true);
    assertThatThrownBy(
            () ->
                service.create(request("sale", "fixed", "1000", NOW, NOW.plus(1, ChronoUnit.DAYS))))
        .isInstanceOf(ApiException.class);
  }

  @Test
  void usedPromotionIsDisabledInsteadOfDeleted() {
    PromotionEntity p = new PromotionEntity();
    p.setId(1L);
    p.setUsedCount(2);
    when(promotions.lockById(1L)).thenReturn(Optional.of(p));
    assertThat(service.delete(1L).deleted()).isFalse();
    assertThat(p.isActive()).isFalse();
    verify(promotions, never()).delete(any());
  }

  @Test
  void usedPromotionKeepsItsCode() {
    PromotionEntity p = new PromotionEntity();
    p.setId(1L);
    p.setCode("OLD");
    p.setUsedCount(3);
    when(promotions.lockById(1L)).thenReturn(Optional.of(p));
    assertThatThrownBy(
            () ->
                service.update(
                    1L, request("NEW", "fixed", "1000", NOW, NOW.plus(1, ChronoUnit.DAYS))))
        .hasMessageContaining("đổi mã");
  }

  @Test
  void stateReflectsTimeAndUsage() {
    PromotionEntity p = new PromotionEntity();
    p.setStartsAt(NOW.plus(1, ChronoUnit.DAYS));
    p.setEndsAt(NOW.plus(2, ChronoUnit.DAYS));
    assertThat(PromotionService.state(p, NOW)).isEqualTo("UPCOMING");
    p.setStartsAt(NOW.minus(2, ChronoUnit.DAYS));
    p.setEndsAt(NOW.minus(1, ChronoUnit.DAYS));
    assertThat(PromotionService.state(p, NOW)).isEqualTo("EXPIRED");
    p.setEndsAt(NOW.plus(1, ChronoUnit.DAYS));
    p.setUsageLimit(5);
    p.setUsedCount(5);
    assertThat(PromotionService.state(p, NOW)).isEqualTo("EXHAUSTED");
    p.setActive(false);
    assertThat(PromotionService.state(p, NOW)).isEqualTo("DISABLED");
  }
}
