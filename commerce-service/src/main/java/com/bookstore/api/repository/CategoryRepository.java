package com.bookstore.api.repository;
import com.bookstore.api.domain.entity.CategoryEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface CategoryRepository extends JpaRepository<CategoryEntity, Long> {
    List<CategoryEntity> findByActiveTrueOrderByNameAsc();
    boolean existsBySlug(String slug);
}

