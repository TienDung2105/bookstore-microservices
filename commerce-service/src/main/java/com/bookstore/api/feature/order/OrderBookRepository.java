package com.bookstore.api.feature.order;

import com.bookstore.api.domain.entity.BookEntity;
import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Truy cập bảng books của phân hệ đặt hàng: đọc giá và khóa dòng khi trừ tồn kho. */
public interface OrderBookRepository extends JpaRepository<BookEntity, Long> {

    List<BookEntity> findByIdIn(Collection<Long> ids);

    /** Khóa theo thứ tự id để hai đơn đồng thời không bị deadlock. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from BookEntity b where b.id in :ids order by b.id")
    List<BookEntity> lockByIds(@Param("ids") Collection<Long> ids);
}
