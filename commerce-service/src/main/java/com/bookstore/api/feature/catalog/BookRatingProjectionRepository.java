package com.bookstore.api.feature.catalog;

import com.bookstore.api.domain.entity.BookEntity;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Đọc điểm đánh giá trung bình từ bảng reviews (không gọi ReviewService). */
public interface BookRatingProjectionRepository extends JpaRepository<BookEntity, Long> {

    interface RatingRow {
        Long getBookId();
        Double getAverage();
        Long getTotal();
    }

    @Query(value = "select book_id as bookId, avg(rating) as average, count(*) as total from reviews "
            + "where active = true and book_id in (:bookIds) group by book_id", nativeQuery = true)
    List<RatingRow> ratings(@Param("bookIds") Collection<Long> bookIds);

    @Query(value = "select count(*) from books where category_id = :categoryId and status = 'ACTIVE'", nativeQuery = true)
    long countActiveInCategory(@Param("categoryId") Long categoryId);
}
