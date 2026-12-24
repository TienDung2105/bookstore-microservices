package com.bookstore.api.feature.order;

import com.bookstore.api.domain.entity.OrderEntity;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CustomerOrderRepository extends JpaRepository<OrderEntity, Long> {

  @Query(
      "select o from OrderEntity o where o.status not in ('PREPARING','FAILED') and o.userId ="
          + " :userId and (:status is null or o.status = cast(:status as String)) order by"
          + " o.createdAt desc")
  Page<OrderEntity> findMine(
      @Param("userId") Long userId, @Param("status") String status, Pageable pageable);

  long countByUserId(Long userId);

  Optional<OrderEntity> findByIdAndUserId(Long id, Long userId);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select o from OrderEntity o where o.id = :id and o.userId = :userId")
  Optional<OrderEntity> lockMine(@Param("id") Long id, @Param("userId") Long userId);

  Optional<OrderEntity> findFirstByUserIdOrderByCreatedAtDesc(Long userId);
}
