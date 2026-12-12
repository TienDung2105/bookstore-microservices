package com.bookstore.api.feature.inventory;

import com.bookstore.api.domain.entity.BookEntity;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface InventoryRepository extends JpaRepository<BookEntity, Long> {

    /** level: null = tất cả, LOW = sắp hết (0 < tồn ≤ ngưỡng), OUT = hết hàng. */
    @Query("select b from BookEntity b where (:q is null or lower(b.title) like lower(concat('%', cast(:q as String), '%')) "
            + "or b.isbn = cast(:q as String)) "
            + "and (:level is null or (cast(:level as String) = 'OUT' and b.stock = 0) "
            + "or (cast(:level as String) = 'LOW' and b.stock > 0 and b.stock <= b.lowStockThreshold)) "
            + "and b.status <> 'INACTIVE' order by b.stock asc, b.title asc")
    Page<BookEntity> search(@Param("q") String q, @Param("level") String level, Pageable pageable);

    Optional<BookEntity> findByIsbn(String isbn);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from BookEntity b where b.id = :id")
    Optional<BookEntity> findForUpdate(@Param("id") Long id);

    @Query("select count(b) from BookEntity b where b.status <> 'INACTIVE'")
    long countTracked();

    @Query("select count(b) from BookEntity b where b.status <> 'INACTIVE' and b.stock = 0")
    long countOutOfStock();

    @Query("select count(b) from BookEntity b where b.status <> 'INACTIVE' and b.stock > 0 and b.stock <= b.lowStockThreshold")
    long countLowStock();

    @Query("select coalesce(sum(b.stock), 0) from BookEntity b where b.status <> 'INACTIVE'")
    long sumStock();
}
