package com.bookstore.api.feature.catalog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.bookstore.api.common.ApiException;
import com.bookstore.api.domain.entity.BookEntity;
import com.bookstore.api.repository.BookRepository;
import com.bookstore.api.repository.CategoryRepository;
import com.bookstore.api.repository.CollectionRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

@ExtendWith(MockitoExtension.class)
class CatalogServiceTest {

    @Mock BookRepository books;
    @Mock CategoryRepository categories;
    @Mock CollectionRepository collections;
    @Mock BookRatingProjectionRepository ratings;
    @InjectMocks CatalogService service;

    private BookEntity book(long id, String status) {
        BookEntity b = new BookEntity();
        b.setId(id);
        b.setTitle("Sách " + id);
        b.setAuthor("");
        b.setPrice(BigDecimal.TEN);
        b.setStatus(status);
        return b;
    }

    @Test
    void sortOptionsMapToFields() {
        assertThat(CatalogService.pageable(0, 20, "price_asc").getSort()).isEqualTo(Sort.by("price").ascending());
        assertThat(CatalogService.pageable(0, 999, "newest").getPageSize()).isEqualTo(CatalogService.MAX_PAGE_SIZE);
    }

    @Test
    void searchRejectsInvertedPriceRange() {
        assertThatThrownBy(() -> service.search(null, null, BigDecimal.TEN, BigDecimal.ONE, false, "newest", 0, 20))
                .isInstanceOf(ApiException.class);
    }

    @Test
    void searchTrimsKeyword() {
        when(books.search(eq("nhà giả kim"), isNull(), isNull(), isNull(), isNull(), anyBoolean(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(book(1, "ACTIVE"))));
        var page = service.search("  nhà   giả kim ", null, null, null, false, "newest", 0, 20);
        assertThat(page.content()).hasSize(1);
        verify(ratings).ratings(anyCollection());
    }

    @Test
    void draftBookIsHidden() {
        when(books.findById(9L)).thenReturn(Optional.of(book(9, "DRAFT")));
        assertThatThrownBy(() -> service.detail(9L)).isInstanceOf(ApiException.class);
    }
}
