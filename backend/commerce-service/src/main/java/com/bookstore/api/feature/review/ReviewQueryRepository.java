package com.bookstore.api.feature.review;

import com.bookstore.api.domain.entity.ReviewEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ReviewQueryRepository extends JpaRepository<ReviewEntity, Long> {

    @Query("select r from ReviewEntity r where r.bookId = :bookId and r.active = true "
            + "and (:rating is null or r.rating = :rating) order by r.createdAt desc")
    Page<ReviewEntity> findVisible(@Param("bookId") Long bookId, @Param("rating") Integer rating, Pageable pageable);

    Optional<ReviewEntity> findByUserIdAndBookId(Long userId, Long bookId);

    /** Mỗi dòng: [rating, số lượng]. */
    @Query("select r.rating, count(r) from ReviewEntity r where r.bookId = :bookId and r.active = true group by r.rating")
    List<Object[]> distribution(@Param("bookId") Long bookId);

    /** Projection chỉ đọc: tên sách và trạng thái. Mỗi dòng: [title, status]. */
    @Query(value = "select title, status from books where id = :bookId", nativeQuery = true)
    List<Object[]> book(@Param("bookId") Long bookId);
}
