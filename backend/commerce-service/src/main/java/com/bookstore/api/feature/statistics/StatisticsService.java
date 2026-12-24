package com.bookstore.api.feature.statistics;

import com.bookstore.api.common.ApiException;
import com.bookstore.api.feature.statistics.StatisticsDtos.DailyPoint;
import com.bookstore.api.feature.statistics.StatisticsDtos.StatisticsReport;
import com.bookstore.api.feature.statistics.StatisticsDtos.TopBook;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import com.bookstore.api.internal.IdentityClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** UC19 Thống kê doanh thu: theo khoảng ngày (giờ Việt Nam), tối đa 366 ngày. */
@Service
public class StatisticsService {

    static final ZoneId ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    static final int MAX_DAYS = 366;
    static final List<String> STATUSES = List.of("PENDING", "CONFIRMED", "SHIPPING", "COMPLETED", "CANCELLED");

    private final StatisticsRepository repository;
    private final Clock clock;

    private final IdentityClient identity;

    public StatisticsService(StatisticsRepository repository, IdentityClient identity, Clock clock) {
        this.identity = identity;
        this.repository = repository;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public StatisticsReport report(LocalDate fromDate, LocalDate toDate) {
        LocalDate today = LocalDate.now(clock.withZone(ZONE));
        LocalDate to = toDate == null ? today : toDate;
        LocalDate from = fromDate == null ? to.minusDays(29) : fromDate;
        if (from.isAfter(to)) {
            throw ApiException.badRequest("Ngày bắt đầu phải trước hoặc bằng ngày kết thúc");
        }
        long days = ChronoUnit.DAYS.between(from, to) + 1;
        if (days > MAX_DAYS) {
            throw ApiException.badRequest("Chỉ thống kê tối đa " + MAX_DAYS + " ngày mỗi lần");
        }
        Instant start = from.atStartOfDay(ZONE).toInstant();
        Instant end = to.plusDays(1).atStartOfDay(ZONE).toInstant();
        Instant previousStart = from.minusDays(days).atStartOfDay(ZONE).toInstant();

        Map<String, Long> statusCounts = new LinkedHashMap<>();
        STATUSES.forEach(s -> statusCounts.put(s, 0L));
        BigDecimal revenue = BigDecimal.ZERO;
        long totalOrders = 0;
        for (Object[] row : repository.statusTotals(start, end)) {
            String status = (String) row[0];
            long count = ((Number) row[1]).longValue();
            statusCounts.put(status, count);
            totalOrders += count;
            if ("COMPLETED".equals(status)) {
                revenue = toDecimal(row[2]);
            }
        }
        BigDecimal previousRevenue = repository.statusTotals(previousStart, start).stream()
                .filter(r -> "COMPLETED".equals(r[0])).map(r -> toDecimal(r[2])).findFirst().orElse(BigDecimal.ZERO);
        long completed = statusCounts.get("COMPLETED");
        BigDecimal average = completed == 0 ? BigDecimal.ZERO
                : revenue.divide(BigDecimal.valueOf(completed), 0, RoundingMode.HALF_UP);

        List<Object[]> alerts = repository.stockAlerts();
        long low = alerts.isEmpty() ? 0 : ((Number) alerts.get(0)[0]).longValue();
        long out = alerts.isEmpty() ? 0 : ((Number) alerts.get(0)[1]).longValue();

        return new StatisticsReport(from, to, revenue, previousRevenue, totalOrders, completed,
                statusCounts.get("CANCELLED"), average, repository.booksSold(start, end),
                identity.customerCount(start, end), statusCounts,
                fillDays(from, to, repository.dailyRevenue(start, end, ZONE.getId())),
                topBooks(repository.topBooks(start, end, 5)), low, out);
    }

    /** Thêm các ngày không có đơn để biểu đồ liền mạch. */
    static List<DailyPoint> fillDays(LocalDate from, LocalDate to, List<Object[]> rows) {
        Map<LocalDate, Object[]> byDay = new HashMap<>();
        for (Object[] row : rows) {
            byDay.put(LocalDate.parse((String) row[0]), row);
        }
        List<DailyPoint> points = new ArrayList<>();
        for (LocalDate d = from; !d.isAfter(to); d = d.plusDays(1)) {
            Object[] row = byDay.get(d);
            points.add(row == null ? new DailyPoint(d, 0, BigDecimal.ZERO)
                    : new DailyPoint(d, ((Number) row[1]).longValue(), toDecimal(row[2])));
        }
        return points;
    }

    private static List<TopBook> topBooks(List<Object[]> rows) {
        return rows.stream().map(r -> new TopBook(r[0] == null ? null : ((Number) r[0]).longValue(), (String) r[1],
                ((Number) r[2]).longValue(), toDecimal(r[3]))).toList();
    }

    private static BigDecimal toDecimal(Object value) {
        if (value == null) {
            return BigDecimal.ZERO;
        }
        return value instanceof BigDecimal b ? b : new BigDecimal(value.toString());
    }
}
