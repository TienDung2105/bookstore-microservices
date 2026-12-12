package com.bookstore.api.feature.catalog;

import com.bookstore.api.common.ApiResponse;
import com.bookstore.api.common.PageResponse;
import com.bookstore.api.feature.catalog.CatalogDtos.BookDetail;
import com.bookstore.api.feature.catalog.CatalogDtos.BookSummary;
import com.bookstore.api.feature.catalog.CatalogDtos.CategoryResponse;
import com.bookstore.api.feature.catalog.CatalogDtos.CollectionResponse;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** API công khai cho khách: không cần đăng nhập. */
@RestController
@RequestMapping("/api/v1")
public class CatalogController {

    private final CatalogService service;

    public CatalogController(CatalogService service) {
        this.service = service;
    }

    @GetMapping("/categories")
    public ApiResponse<List<CategoryResponse>> categories() {
        return ApiResponse.ok(service.categories());
    }

    @GetMapping("/collections")
    public ApiResponse<List<CollectionResponse>> collections() {
        return ApiResponse.ok(service.collections());
    }

    @GetMapping("/collections/{id}/books")
    public ApiResponse<PageResponse<BookSummary>> collectionBooks(@PathVariable Long id,
                                                                  @RequestParam(defaultValue = "0") int page,
                                                                  @RequestParam(defaultValue = "10") int size) {
        return ApiResponse.ok(service.collectionBooks(id, page, size));
    }

    @GetMapping("/books")
    public ApiResponse<PageResponse<BookSummary>> search(@RequestParam(required = false) String q,
                                                         @RequestParam(required = false) Long categoryId,
                                                         @RequestParam(required = false) BigDecimal minPrice,
                                                         @RequestParam(required = false) BigDecimal maxPrice,
                                                         @RequestParam(defaultValue = "false") boolean inStock,
                                                         @RequestParam(defaultValue = "newest") String sort,
                                                         @RequestParam(defaultValue = "0") int page,
                                                         @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.ok(service.search(q, categoryId, minPrice, maxPrice, inStock, sort, page, size));
    }

    @GetMapping("/books/{id}")
    public ApiResponse<BookDetail> detail(@PathVariable Long id) {
        return ApiResponse.ok(service.detail(id));
    }
}
