package com.bookstore.api.feature.favorite;

import com.bookstore.api.common.ApiException;
import com.bookstore.api.common.PageResponse;
import com.bookstore.api.domain.entity.BookEntity;
import com.bookstore.api.domain.entity.FavoriteEntity;
import com.bookstore.api.feature.favorite.FavoriteDtos.FavoriteBook;
import com.bookstore.api.feature.favorite.FavoriteDtos.FavoriteStatus;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** UC08 Quản lý sách yêu thích. */
@Service
public class FavoriteService {

    private final FavoriteListRepository favorites;
    private final FavoriteBookRepository books;

    public FavoriteService(FavoriteListRepository favorites, FavoriteBookRepository books) {
        this.favorites = favorites;
        this.books = books;
    }

    @Transactional(readOnly = true)
    public PageResponse<FavoriteBook> list(Long userId, int page, int size) {
        Page<FavoriteEntity> entries = favorites.findByUserIdOrderByIdDesc(userId,
                PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50)));
        Map<Long, BookEntity> byId = books.findByIdIn(entries.map(FavoriteEntity::getBookId).getContent())
                .stream().collect(Collectors.toMap(BookEntity::getId, Function.identity()));
        List<FavoriteBook> content = entries.getContent().stream()
                .map(f -> byId.get(f.getBookId()))
                .filter(Objects::nonNull)
                .map(FavoriteService::toBook)
                .toList();
        return PageResponse.of(new PageImpl<>(content, entries.getPageable(), entries.getTotalElements()), Function.identity());
    }

    @Transactional(readOnly = true)
    public FavoriteStatus status(Long userId, Long bookId) {
        return new FavoriteStatus(bookId, favorites.existsByUserIdAndBookId(userId, bookId), favorites.countByUserId(userId));
    }

    @Transactional
    public FavoriteStatus add(Long userId, Long bookId) {
        BookEntity book = books.findById(bookId).orElseThrow(() -> ApiException.notFound("Sách không tồn tại"));
        if ("DRAFT".equals(book.getStatus())) {
            throw ApiException.notFound("Sách không tồn tại");
        }
        if (!favorites.existsByUserIdAndBookId(userId, bookId)) {
            FavoriteEntity f = new FavoriteEntity();
            f.setUserId(userId);
            f.setBookId(bookId);
            try {
                favorites.saveAndFlush(f);
            } catch (DataIntegrityViolationException ignored) {
                // Bấm hai lần liên tiếp: bản ghi đã tồn tại, coi như thành công.
            }
        }
        return status(userId, bookId);
    }

    @Transactional
    public FavoriteStatus remove(Long userId, Long bookId) {
        favorites.deleteByUserIdAndBookId(userId, bookId);
        return status(userId, bookId);
    }

    static FavoriteBook toBook(BookEntity b) {
        return new FavoriteBook(b.getId(), b.getTitle(), b.getAuthor(), b.getImageUrl(), b.getPrice(), b.getListPrice(),
                b.getStock(), b.getStatus(), "ACTIVE".equals(b.getStatus()));
    }
}
