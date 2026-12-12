package com.bookstore.api.feature.statistics;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

import com.bookstore.api.common.ApiException;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class StatisticsServiceTest {

    @Mock StatisticsRepository repository;
    @Mock com.bookstore.api.internal.IdentityClient identity;
    StatisticsService service;

    final LocalDate from = LocalDate.of(2026, 11, 1);
    final LocalDate to = LocalDate.of(2026, 11, 3);
    final Instant start = from.atStartOfDay(StatisticsService.ZONE).toInstant();

    @BeforeEach
    void setUp() {
        service = new StatisticsService(repository, identity, Clock.fixed(Instant.parse("2026-11-03T03:00:00Z"), StatisticsService.ZONE));
        when(repository.statusTotals(eq(start), any())).thenReturn(List.<Object[]>of(
                new Object[]{"COMPLETED", 4L, new BigDecimal("800000")},
                new Object[]{"CANCELLED", 1L, new BigDecimal("90000")},
                new Object[]{"PENDING", 2L, new BigDecimal("300000")}));
        when(repository.statusTotals(any(), eq(start))).thenReturn(List.<Object[]>of(new Object[]{"COMPLETED", 2L, new BigDecimal("400000")}));
        when(repository.dailyRevenue(any(), any(), anyString())).thenReturn(List.<Object[]>of(new Object[]{"2026-11-02", 4L, new BigDecimal("800000")}));
        when(repository.topBooks(any(), any(), anyInt())).thenReturn(List.<Object[]>of(new Object[]{1L, "Mắt biếc", 6L, new BigDecimal("480000")}));
        when(repository.booksSold(any(), any())).thenReturn(9L);
        when(repository.stockAlerts()).thenReturn(List.<Object[]>of(new Object[]{3L, 1L}));
    }

    @Test
    void reportAggregatesCompletedOrders() {
        var r = service.report(from, to);
        assertThat(r.revenue()).isEqualByComparingTo("800000");
        assertThat(r.previousRevenue()).isEqualByComparingTo("400000");
        assertThat(r.totalOrders()).isEqualTo(7);
        assertThat(r.completedOrders()).isEqualTo(4);
        assertThat(r.cancelledOrders()).isEqualTo(1);
        assertThat(r.averageOrderValue()).isEqualByComparingTo("200000");
        assertThat(r.statusCounts()).containsEntry("SHIPPING", 0L);
        assertThat(r.topBooks()).hasSize(1);
        assertThat(r.lowStock()).isEqualTo(3);
        assertThat(r.outOfStock()).isEqualTo(1);
    }

    @Test
    void dailySeriesHasEveryDay() {
        var daily = service.report(from, to).daily();
        assertThat(daily).hasSize(3);
        assertThat(daily.get(0).revenue()).isEqualByComparingTo("0");
        assertThat(daily.get(1).orders()).isEqualTo(4);
    }

    @Test
    void defaultsToLast30Days() {
        var r = service.report(null, null);
        assertThat(r.to()).isEqualTo(LocalDate.of(2026, 11, 3));
        assertThat(r.from()).isEqualTo(LocalDate.of(2026, 10, 5));
    }

    @Test
    void rejectsInvalidRanges() {
        assertThatThrownBy(() -> service.report(to, from)).isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> service.report(LocalDate.of(2024, 1, 1), to)).hasMessageContaining("366");
    }
}
