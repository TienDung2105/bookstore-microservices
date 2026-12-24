package com.bookstore.api.repository;
import com.bookstore.api.domain.entity.ArticleEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
public interface ArticleRepository extends JpaRepository<ArticleEntity, Long> {
    Page<ArticleEntity> findByStatusOrderByCreatedAtDesc(String status, Pageable pageable);
    Optional<ArticleEntity> findBySlugAndStatus(String slug, String status);
    boolean existsBySlug(String slug);
}

