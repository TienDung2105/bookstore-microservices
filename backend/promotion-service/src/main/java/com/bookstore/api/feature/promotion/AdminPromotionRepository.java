package com.bookstore.api.feature.promotion;

import com.bookstore.api.domain.entity.PromotionEntity;
import java.time.Instant;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AdminPromotionRepository extends JpaRepository<PromotionEntity, Long> {
  @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
  @Query("select p from PromotionEntity p where p.id=:id")
  java.util.Optional<PromotionEntity> lockById(@Param("id") Long id);

  /** Bộ lọc đồng nhất với trạng thái trả về, bao gồm mã đã hết lượt. */
  @Query(
      "select p from PromotionEntity p where (:q is null or upper(p.code) like upper(concat('%',"
          + " cast(:q as String), '%')) or lower(p.name) like lower(concat('%', cast(:q as String),"
          + " '%'))) and (:state is null or (cast(:state as String) = 'DISABLED' and p.active ="
          + " false) or (cast(:state as String) = 'RUNNING' and p.active = true and p.startsAt <="
          + " :now and p.endsAt > :now and (p.usageLimit is null or p.usedCount < p.usageLimit))"
          + " or (cast(:state as String) = 'EXHAUSTED' and p.active = true and p.startsAt <= :now"
          + " and p.endsAt > :now and p.usageLimit is not null and p.usedCount >= p.usageLimit)"
          + " or (cast(:state as String) = 'UPCOMING' and p.active = true"
          + " and p.startsAt > :now) or (cast(:state as String) = 'EXPIRED' and p.active = true and"
          + " p.endsAt <= :now)) order by p.createdAt desc")
  Page<PromotionEntity> search(
      @Param("q") String q,
      @Param("state") String state,
      @Param("now") Instant now,
      Pageable pageable);

  boolean existsByCodeIgnoreCase(String code);

  boolean existsByCodeIgnoreCaseAndIdNot(String code, Long id);
}
