package com.bookstore.api.feature.catalogadmin;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;

public final class AdminCatalogDtos {

    private AdminCatalogDtos() { }

    public record BookRequest(
            @Pattern(regexp = "^$|^[0-9X-]{10,17}$", message = "ISBN chỉ gồm 10–13 chữ số") String isbn,
            @NotBlank(message = "Vui lòng nhập tên sách") @Size(max = 250) String title,
            @NotBlank(message = "Vui lòng nhập tác giả") @Size(max = 160) String author,
            @Size(max = 160) String publisher,
            @Min(value = 1000, message = "Năm xuất bản không hợp lệ") @Max(value = 2100, message = "Năm xuất bản không hợp lệ") Integer publishedYear,
            String description,
            @Size(max = 1000) String imageUrl,
            @NotNull(message = "Vui lòng nhập giá bán") @DecimalMin(value = "0", message = "Giá bán không được âm") BigDecimal price,
            @DecimalMin(value = "0", message = "Giá bìa không được âm") BigDecimal listPrice,
            @NotNull(message = "Vui lòng nhập tồn kho") @Min(value = 0, message = "Tồn kho không được âm") Integer stock,
            @Min(value = 1, message = "Số trang phải lớn hơn 0") Integer pages,
            @Size(max = 40) String dimensions,
            @Size(max = 60) String ageGroup,
            Long categoryId,
            @Pattern(regexp = "DRAFT|ACTIVE|INACTIVE", message = "Trạng thái không hợp lệ") String status) { }

    public record AdminBook(Long id, String isbn, String title, String author, String publisher, Integer publishedYear,
                            String description, String imageUrl, BigDecimal price, BigDecimal listPrice, int stock,
                            Integer pages, String dimensions, String ageGroup, Long categoryId, String status,
                            Instant updatedAt) { }

    public record DeleteResult(boolean deleted, String status) { }

    public record CategoryRequest(
            @NotBlank(message = "Vui lòng nhập tên danh mục") @Size(max = 120) String name,
            String description,
            Boolean active) { }

    public record AdminCategory(Long id, String name, String slug, String description, boolean active, long bookCount) { }
}
