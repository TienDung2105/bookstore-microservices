package com.bookstore.api.repository;
import com.bookstore.api.domain.entity.OrderEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.Instant;
import java.util.List;
public interface OrderRepository extends JpaRepository<OrderEntity, Long> {
    Page<OrderEntity> findByUserId(Long userId, Pageable pageable);
    Page<OrderEntity> findAllByOrderByCreatedAtDesc(Pageable pageable);
    Page<OrderEntity> findByStatusOrderByCreatedAtDesc(String status, Pageable pageable);
    long countByStatusAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(String status, Instant from, Instant to);
    long countByStatusAndCreatedAtGreaterThanEqual(String status, Instant from);
    long countByStatusAndCreatedAtLessThan(String status, Instant to);
    long countByStatus(String status);
    java.util.List<OrderEntity> findByCreatedAtGreaterThanEqualAndCreatedAtLessThan(Instant from, Instant to);
    java.util.List<OrderEntity> findByCreatedAtGreaterThanEqual(Instant from);
    java.util.List<OrderEntity> findByCreatedAtLessThan(Instant to);

    @Query("select o.status, count(o), sum(case when o.status = 'COMPLETED' then o.total else null end) "
            + "from OrderEntity o where (:from is null or o.createdAt >= :from) "
            + "and (:to is null or o.createdAt < :to) group by o.status")
    List<Object[]> summarizeByStatusAndCreatedAt(@Param("from") Instant from, @Param("to") Instant to);
}

