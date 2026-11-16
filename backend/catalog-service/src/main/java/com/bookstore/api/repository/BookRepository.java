package com.bookstore.api.repository;

import com.bookstore.api.domain.entity.BookEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BookRepository extends JpaRepository<BookEntity, Long> {
  @Query(
      "select b from BookEntity b where b.status = 'ACTIVE' and (:q is null or lower(b.title) like"
          + " lower(concat('%', cast(:q as String), '%')) or lower(b.author) like lower(concat('%',"
          + " cast(:q as String), '%'))) and (:categoryId is null or b.categoryId = :categoryId)"
          + " and (:ageGroup is null or b.ageGroup = cast(:ageGroup as String)) and (:minPrice is"
          + " null or b.price >= :minPrice) and (:maxPrice is null or b.price <= :maxPrice) and"
          + " (:inStock = false or :inStock = true)")
  Page<BookEntity> search(
      @Param("q") String q,
      @Param("categoryId") Long categoryId,
      @Param("ageGroup") String ageGroup,
      @Param("minPrice") java.math.BigDecimal minPrice,
      @Param("maxPrice") java.math.BigDecimal maxPrice,
      @Param("inStock") boolean inStock,
      Pageable pageable);

  Page<BookEntity> findByStatus(String status, Pageable pageable);

  Page<BookEntity> findByStatusAndCategoryId(String status, Long categoryId, Pageable pageable);

  Page<BookEntity> findByStatusAndCollections_Id(
      String status, Long collectionId, Pageable pageable);

  long countByStatus(String status);

  long countByStatusAndCategoryId(String status, Long categoryId);
}
