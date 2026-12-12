package com.bookstore.api.feature.orderadmin;

import com.bookstore.api.domain.entity.OrderEntity;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AdminOrderRepository extends JpaRepository<OrderEntity, Long> {

    @Query("select o from OrderEntity o where (:status is null or o.status = cast(:status as String)) "
            + "and (:orderId is null or o.id = :orderId) "
            + "and (:q is null or lower(o.recipientName) like lower(concat('%', cast(:q as String), '%')) "
            + "or o.recipientPhone like concat('%', cast(:q as String), '%')) "
            + "order by o.createdAt desc")
    Page<OrderEntity> search(@Param("status") String status, @Param("orderId") Long orderId, @Param("q") String q,
                             Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from OrderEntity o where o.id = :id")
    Optional<OrderEntity> lockById(@Param("id") Long id);

    @Query("select o.status, count(o) from OrderEntity o group by o.status")
    List<Object[]> countByStatus();

}
