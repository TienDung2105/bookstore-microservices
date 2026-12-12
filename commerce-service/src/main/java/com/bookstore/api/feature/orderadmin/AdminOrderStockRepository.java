package com.bookstore.api.feature.orderadmin;

import com.bookstore.api.domain.entity.BookEntity;
import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Hoàn tồn kho khi quản trị viên hủy đơn. */
public interface AdminOrderStockRepository extends JpaRepository<BookEntity, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from BookEntity b where b.id in :ids order by b.id")
    List<BookEntity> lockByIds(@Param("ids") Collection<Long> ids);
}
