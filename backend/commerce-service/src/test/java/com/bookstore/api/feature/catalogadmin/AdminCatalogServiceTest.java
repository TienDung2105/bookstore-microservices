package com.bookstore.api.feature.catalogadmin;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.bookstore.api.common.ApiException;
import com.bookstore.api.domain.entity.BookEntity;
import com.bookstore.api.domain.entity.CategoryEntity;
import com.bookstore.api.feature.catalogadmin.AdminCatalogDtos.BookRequest;
import com.bookstore.api.feature.catalogadmin.AdminCatalogDtos.CategoryRequest;
import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AdminCatalogServiceTest {

    @Mock AdminBookRepository books;
    @Mock AdminCategoryRepository categories;
    @InjectMocks AdminCatalogService service;

    private BookRequest request(String isbn, String price, String listPrice, Long categoryId, String status) {
        return new BookRequest(isbn, "Dế Mèn phiêu lưu ký", "Tô Hoài", "Kim Đồng", 2020, "", "",
                new BigDecimal(price), listPrice == null ? null : new BigDecimal(listPrice), 10, 144, "13x20",
                "", categoryId, status);
    }

    @Test
    void createRejectsDuplicateIsbn() {
        when(categories.existsById(1L)).thenReturn(true);
        when(books.existsByIsbn("9786042000001")).thenReturn(true);
        assertThatThrownBy(() -> service.createBook(request("9786042000001", "50000", null, 1L, "ACTIVE")))
                .isInstanceOf(ApiException.class).hasMessageContaining("ISBN");
    }

    @Test
    void listPriceMustNotBeBelowPrice() {
        assertThatThrownBy(() -> service.createBook(request(null, "50000", "40000", 1L, "DRAFT")))
                .isInstanceOf(ApiException.class).hasMessageContaining("Giá bìa");
    }

    @Test
    void activeBookNeedsCategory() {
        assertThatThrownBy(() -> service.createBook(request(null, "50000", null, null, "ACTIVE")))
                .isInstanceOf(ApiException.class).hasMessageContaining("danh mục");
    }

    @Test
    void createSavesTrimmedBook() {
        when(categories.existsById(1L)).thenReturn(true);
        when(books.save(any())).thenAnswer(inv -> inv.getArgument(0));
        var book = service.createBook(request(" ", "50000", "60000", 1L, "ACTIVE"));
        assertThat(book.isbn()).isNull();
        assertThat(book.status()).isEqualTo("ACTIVE");
        assertThat(book.listPrice()).isEqualByComparingTo("60000");
    }

    @Test
    void deleteOrderedBookMarksInactive() {
        BookEntity book = new BookEntity();
        book.setId(3L);
        book.setStatus("ACTIVE");
        when(books.findById(3L)).thenReturn(Optional.of(book));
        when(books.hasOrders(3L)).thenReturn(true);
        var result = service.deleteBook(3L);
        assertThat(result.deleted()).isFalse();
        assertThat(book.getStatus()).isEqualTo("INACTIVE");
        verify(books, never()).delete(any());
    }

    @Test
    void deleteUnorderedBookRemovesIt() {
        BookEntity book = new BookEntity();
        book.setId(4L);
        when(books.findById(4L)).thenReturn(Optional.of(book));
        when(books.hasOrders(4L)).thenReturn(false);
        assertThat(service.deleteBook(4L).deleted()).isTrue();
        verify(books).delete(book);
    }

    @Test
    void categoryWithBooksCannotBeDeleted() {
        CategoryEntity c = new CategoryEntity();
        c.setId(2L);
        when(categories.findById(2L)).thenReturn(Optional.of(c));
        when(books.countByCategoryId(2L)).thenReturn(4L);
        assertThatThrownBy(() -> service.deleteCategory(2L)).isInstanceOf(ApiException.class).hasMessageContaining("4 sách");
    }

    @Test
    void createCategoryBuildsUniqueSlug() {
        when(categories.existsBySlug("van-hoc-viet-nam")).thenReturn(true);
        when(categories.existsBySlug("van-hoc-viet-nam-2")).thenReturn(false);
        when(categories.save(any())).thenAnswer(inv -> {
            CategoryEntity c = inv.getArgument(0);
            c.setId(9L);
            return c;
        });
        var created = service.createCategory(new CategoryRequest(" Văn học Việt Nam ", null, null));
        assertThat(created.slug()).isEqualTo("van-hoc-viet-nam-2");
        assertThat(created.active()).isTrue();
    }

    @Test
    void isbnIsStoredWithoutHyphens() {
        when(categories.existsById(1L)).thenReturn(true);
        when(books.existsByIsbn("9786040000011")).thenReturn(true);
        assertThatThrownBy(() -> service.createBook(request("978-604-0-00001-1", "50000", null, 1L, "ACTIVE")))
                .hasMessageContaining("ISBN");
        assertThat(AdminCatalogService.normalizeIsbn(" 604-1-0852-5x ")).isEqualTo("604108525X");
        assertThat(AdminCatalogService.normalizeIsbn(" - ")).isNull();
    }

    @Test
    void slugHandlesVietnameseLetters() {
        assertThat(Slugs.of("Đời sống & Kỹ năng")).isEqualTo("doi-song-ky-nang");
    }
}
