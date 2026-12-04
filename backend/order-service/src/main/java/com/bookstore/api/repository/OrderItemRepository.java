package com.bookstore.api.repository;

import com.bookstore.api.domain.entity.OrderItemEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OrderItemRepository extends JpaRepository<OrderItemEntity, Long> {
  @Query(
      "select (count(i) > 0) from OrderItemEntity i where i.bookId = :bookId and i.order.userId ="
          + " :userId and i.order.status = :status")
  boolean wasBoughtInStatus(
      @Param("bookId") Long bookId, @Param("userId") Long userId, @Param("status") String status);
}
