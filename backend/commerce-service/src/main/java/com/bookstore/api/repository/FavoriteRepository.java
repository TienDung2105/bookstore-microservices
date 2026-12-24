package com.bookstore.api.repository;
import com.bookstore.api.domain.entity.FavoriteEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
public interface FavoriteRepository extends JpaRepository<FavoriteEntity, Long> {
    List<FavoriteEntity> findByUserId(Long userId);
    Optional<FavoriteEntity> findByUserIdAndBookId(Long userId, Long bookId);
}

