package com.bookstore.api.feature.favorite;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.bookstore.api.common.ApiException;
import com.bookstore.api.domain.entity.BookEntity;
import com.bookstore.api.domain.entity.FavoriteEntity;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

@ExtendWith(MockitoExtension.class)
class FavoriteServiceTest {

    @Mock FavoriteListRepository favorites;
    @Mock FavoriteBookRepository books;
    @InjectMocks FavoriteService service;

    private static BookEntity book(long id, String status) {
        BookEntity b = new BookEntity();
        b.setId(id);
        b.setTitle("Sách " + id);
        b.setStatus(status);
        b.setPrice(new BigDecimal("60000"));
        return b;
    }

    @Test
    void addIsIdempotent() {
        when(books.findById(2L)).thenReturn(Optional.of(book(2L, "ACTIVE")));
        when(favorites.existsByUserIdAndBookId(1L, 2L)).thenReturn(true);
        assertThat(service.add(1L, 2L).favorite()).isTrue();
        verify(favorites, never()).saveAndFlush(any());
    }

    @Test
    void draftBookCannotBeFavorited() {
        when(books.findById(3L)).thenReturn(Optional.of(book(3L, "DRAFT")));
        assertThatThrownBy(() -> service.add(1L, 3L)).isInstanceOf(ApiException.class);
    }

    @Test
    void listKeepsOrderAndFlagsInactiveBooks() {
        FavoriteEntity f1 = new FavoriteEntity();
        f1.setBookId(5L);
        FavoriteEntity f2 = new FavoriteEntity();
        f2.setBookId(4L);
        when(favorites.findByUserIdOrderByIdDesc(any(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(f1, f2), PageRequest.of(0, 20), 2));
        when(books.findByIdIn(anyCollection())).thenReturn(List.of(book(4L, "ACTIVE"), book(5L, "INACTIVE")));
        var page = service.list(1L, 0, 20);
        assertThat(page.content()).extracting(FavoriteDtos.FavoriteBook::id).containsExactly(5L, 4L);
        assertThat(page.content().get(0).available()).isFalse();
        assertThat(page.totalElements()).isEqualTo(2);
    }
}
