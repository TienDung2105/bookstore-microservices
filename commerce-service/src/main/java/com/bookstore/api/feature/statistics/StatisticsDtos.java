package com.bookstore.api.feature.statistics;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public final class StatisticsDtos {

    private StatisticsDtos() { }

    public record DailyPoint(LocalDate date, long orders, BigDecimal revenue) { }

    public record TopBook(Long bookId, String title, long quantity, BigDecimal revenue) { }

    /**
     * revenue và các chỉ số "completed" chỉ tính đơn COMPLETED; totalOrders tính mọi trạng thái.
     * previousRevenue là doanh thu của khoảng liền trước cùng độ dài, để so sánh tăng/giảm.
     */
    public record StatisticsReport(LocalDate from, LocalDate to, BigDecimal revenue, BigDecimal previousRevenue,
                                   long totalOrders, long completedOrders, long cancelledOrders,
                                   BigDecimal averageOrderValue, long booksSold, long newCustomers,
                                   Map<String, Long> statusCounts, List<DailyPoint> daily, List<TopBook> topBooks,
                                   long lowStock, long outOfStock) { }
}
