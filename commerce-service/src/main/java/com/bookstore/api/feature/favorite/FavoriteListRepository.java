package com.bookstore.api.feature.favorite;

import com.bookstore.api.domain.entity.FavoriteEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FavoriteListRepository extends JpaRepository<FavoriteEntity, Long> {

    Page<FavoriteEntity> findByUserIdOrderByIdDesc(Long userId, Pageable pageable);

    boolean existsByUserIdAndBookId(Long userId, Long bookId);

    long deleteByUserIdAndBookId(Long userId, Long bookId);

    long countByUserId(Long userId);
}
