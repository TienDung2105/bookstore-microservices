package com.bookstore.api.feature.statistics;

import com.bookstore.api.domain.entity.OrderEntity;
import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Truy vấn tổng hợp chỉ đọc cho báo cáo; khoảng thời gian dạng [from, to). */
public interface StatisticsRepository extends JpaRepository<OrderEntity, Long> {

    /** Mỗi dòng: [status, số đơn, tổng tiền]. */
    @Query(value = "select status, count(*), coalesce(sum(total), 0) from orders "
            + "where created_at >= :from and created_at < :to group by status", nativeQuery = true)
    List<Object[]> statusTotals(@Param("from") Instant from, @Param("to") Instant to);

    /** Doanh thu theo ngày địa phương. Mỗi dòng: [yyyy-MM-dd, số đơn hoàn thành, doanh thu]. */
    @Query(value = "select to_char(created_at at time zone :zone, 'YYYY-MM-DD') as d, count(*), coalesce(sum(total), 0) "
            + "from orders where status = 'COMPLETED' and created_at >= :from and created_at < :to "
            + "group by d order by d", nativeQuery = true)
    List<Object[]> dailyRevenue(@Param("from") Instant from, @Param("to") Instant to, @Param("zone") String zone);

    /** Sách bán chạy trong các đơn hoàn thành. Mỗi dòng: [book_id, tên sách, số lượng, doanh thu]. */
    @Query(value = "select i.book_id, max(i.book_title), sum(i.quantity) as qty, sum(i.line_total) "
            + "from order_items i join orders o on o.id = i.order_id "
            + "where o.status = 'COMPLETED' and o.created_at >= :from and o.created_at < :to "
            + "group by i.book_id order by qty desc, max(i.book_title) limit :limit", nativeQuery = true)
    List<Object[]> topBooks(@Param("from") Instant from, @Param("to") Instant to, @Param("limit") int limit);

    @Query(value = "select coalesce(sum(i.quantity), 0) from order_items i join orders o on o.id = i.order_id "
            + "where o.status = 'COMPLETED' and o.created_at >= :from and o.created_at < :to", nativeQuery = true)
    long booksSold(@Param("from") Instant from, @Param("to") Instant to);

    /** [sắp hết, hết hàng] trên các sách chưa ngừng bán. */
    @Query(value = "select count(*) filter (where stock > 0 and stock <= low_stock_threshold), "
            + "count(*) filter (where stock = 0) from books where status <> 'INACTIVE'", nativeQuery = true)
    List<Object[]> stockAlerts();
}
