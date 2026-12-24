package com.bookstore.api.feature.catalogadmin;

import com.bookstore.api.domain.entity.BookEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AdminBookRepository extends JpaRepository<BookEntity, Long> {

    @Query("select b from BookEntity b where (:q is null or lower(b.title) like lower(concat('%', cast(:q as String), '%')) "
            + "or lower(b.author) like lower(concat('%', cast(:q as String), '%')) or b.isbn = cast(:q as String)) "
            + "and (:categoryId is null or b.categoryId = :categoryId) and (:status is null or b.status = cast(:status as String)) "
            + "order by b.updatedAt desc")
    Page<BookEntity> search(@Param("q") String q, @Param("categoryId") Long categoryId, @Param("status") String status,
                            Pageable pageable);

    boolean existsByIsbn(String isbn);

    boolean existsByIsbnAndIdNot(String isbn, Long id);

    long countByCategoryId(Long categoryId);

    /** Sách đã từng nằm trong đơn hàng thì không xóa cứng để giữ lịch sử. */
    @Query(value = "select count(*) > 0 from order_items where book_id = :bookId", nativeQuery = true)
    boolean hasOrders(@Param("bookId") Long bookId);
}
