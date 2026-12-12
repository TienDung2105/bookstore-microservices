package com.bookstore.api.feature.cart;

import com.bookstore.api.domain.entity.BookEntity;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/** Projection chỉ đọc trên bảng books phục vụ giỏ hàng. */
public interface CartBookRepository extends JpaRepository<BookEntity, Long> {

    List<BookEntity> findByIdIn(Collection<Long> ids);
}
