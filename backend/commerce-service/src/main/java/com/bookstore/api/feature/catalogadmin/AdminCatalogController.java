package com.bookstore.api.feature.catalogadmin;

import com.bookstore.api.common.ApiResponse;
import com.bookstore.api.common.PageResponse;
import com.bookstore.api.feature.catalogadmin.AdminCatalogDtos.AdminBook;
import com.bookstore.api.feature.catalogadmin.AdminCatalogDtos.AdminCategory;
import com.bookstore.api.feature.catalogadmin.AdminCatalogDtos.BookRequest;
import com.bookstore.api.feature.catalogadmin.AdminCatalogDtos.CategoryRequest;
import com.bookstore.api.feature.catalogadmin.AdminCatalogDtos.DeleteResult;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin")
public class AdminCatalogController {

    private final AdminCatalogService service;

    public AdminCatalogController(AdminCatalogService service) {
        this.service = service;
    }

    @GetMapping("/books")
    public ApiResponse<PageResponse<AdminBook>> books(@RequestParam(required = false) String q,
                                                      @RequestParam(required = false) Long categoryId,
                                                      @RequestParam(required = false) String status,
                                                      @RequestParam(defaultValue = "0") int page,
                                                      @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.ok(service.searchBooks(q, categoryId, status, page, size));
    }

    @GetMapping("/books/{id}")
    public ApiResponse<AdminBook> book(@PathVariable Long id) {
        return ApiResponse.ok(service.getBook(id));
    }

    @PostMapping("/books")
    public ApiResponse<AdminBook> createBook(@Valid @RequestBody BookRequest request) {
        return ApiResponse.ok("Đã thêm sách", service.createBook(request));
    }

    @PutMapping("/books/{id}")
    public ApiResponse<AdminBook> updateBook(@PathVariable Long id, @Valid @RequestBody BookRequest request) {
        return ApiResponse.ok("Đã cập nhật sách", service.updateBook(id, request));
    }

    @DeleteMapping("/books/{id}")
    public ApiResponse<DeleteResult> deleteBook(@PathVariable Long id) {
        DeleteResult result = service.deleteBook(id);
        return ApiResponse.ok(result.deleted() ? "Đã xóa sách" : "Sách đã có đơn hàng nên được chuyển sang ngừng kinh doanh", result);
    }

    @GetMapping("/categories")
    public ApiResponse<List<AdminCategory>> categories() {
        return ApiResponse.ok(service.listCategories());
    }

    @PostMapping("/categories")
    public ApiResponse<AdminCategory> createCategory(@Valid @RequestBody CategoryRequest request) {
        return ApiResponse.ok("Đã thêm danh mục", service.createCategory(request));
    }

    @PutMapping("/categories/{id}")
    public ApiResponse<AdminCategory> updateCategory(@PathVariable Long id, @Valid @RequestBody CategoryRequest request) {
        return ApiResponse.ok("Đã cập nhật danh mục", service.updateCategory(id, request));
    }

    @DeleteMapping("/categories/{id}")
    public ApiResponse<Void> deleteCategory(@PathVariable Long id) {
        service.deleteCategory(id);
        return ApiResponse.message("Đã xóa danh mục");
    }
}
