package com.bookstore.api.repository;
import com.bookstore.api.domain.entity.ReviewEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
public interface ReviewRepository extends JpaRepository<ReviewEntity, Long> {
    Page<ReviewEntity> findByBookIdAndActiveTrue(Long bookId, Pageable pageable);
    Optional<ReviewEntity> findByUserIdAndBookId(Long userId, Long bookId);
}

