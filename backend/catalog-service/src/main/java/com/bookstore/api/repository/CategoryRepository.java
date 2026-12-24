package com.bookstore.api.repository;

import com.bookstore.api.domain.entity.CategoryEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CategoryRepository extends JpaRepository<CategoryEntity, Long> {
  List<CategoryEntity> findByActiveTrueOrderByNameAsc();

  boolean existsBySlug(String slug);
}
