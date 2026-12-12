package com.bookstore.api.feature.favorite;

import com.bookstore.api.domain.entity.BookEntity;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/** Projection chỉ đọc trên bảng books phục vụ danh sách yêu thích. */
public interface FavoriteBookRepository extends JpaRepository<BookEntity, Long> {

    List<BookEntity> findByIdIn(Collection<Long> ids);
}
