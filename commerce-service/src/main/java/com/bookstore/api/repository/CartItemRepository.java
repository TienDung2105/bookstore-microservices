package com.bookstore.api.repository;
import com.bookstore.api.domain.entity.CartItemEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
public interface CartItemRepository extends JpaRepository<CartItemEntity, Long> {
    List<CartItemEntity> findByUserIdOrderById(Long userId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from CartItemEntity c where c.userId = :userId order by c.id")
    List<CartItemEntity> findLockedByUserId(@Param("userId") Long userId);
    Optional<CartItemEntity> findByUserIdAndBookId(Long userId, Long bookId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from CartItemEntity c where c.userId = :userId and c.bookId = :bookId")
    Optional<CartItemEntity> findByUserIdAndBookIdForUpdate(
            @Param("userId") Long userId,
            @Param("bookId") Long bookId
    );
    void deleteByUserId(Long userId);
}

