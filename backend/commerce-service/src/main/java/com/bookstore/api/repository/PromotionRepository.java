package com.bookstore.api.repository;
import com.bookstore.api.domain.entity.PromotionEntity;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;
public interface PromotionRepository extends JpaRepository<PromotionEntity, Long> {
    Optional<PromotionEntity> findByCodeIgnoreCase(String code);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from PromotionEntity p where p.id = :id")
    Optional<PromotionEntity> findByIdForUpdate(@Param("id") Long id);
    @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select p from PromotionEntity p where upper(p.code) = upper(:code)")
    Optional<PromotionEntity> findByCodeForUpdate(@Param("code") String code);
}

