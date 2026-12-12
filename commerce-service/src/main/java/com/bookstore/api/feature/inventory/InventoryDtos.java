package com.bookstore.api.feature.inventory;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import java.math.BigDecimal;
import java.time.Instant;

public final class InventoryDtos {

    private InventoryDtos() { }

    /** level: OK, LOW hoặc OUT. */
    public record InventoryItem(Long id, String isbn, String title, String author, String imageUrl, BigDecimal price,
                                BigDecimal listPrice, int stock, int lowStockThreshold, String status, String level,
                                Instant updatedAt) { }

    public record InventorySummary(long totalTitles, long totalUnits, long lowStock, long outOfStock) { }

    /**
     * Cập nhật tồn kho: đặt "stock" tuyệt đối hoặc "adjustment" (nhập +, xuất −), không dùng cả hai.
     * Các trường khác để null nếu không đổi.
     */
    public record UpdateInventoryRequest(
            @Min(value = 0, message = "Tồn kho không được âm") Integer stock,
            Integer adjustment,
            @DecimalMin(value = "0", message = "Giá bán không được âm") BigDecimal price,
            @DecimalMin(value = "0", message = "Giá bìa không được âm") BigDecimal listPrice,
            @Min(value = 0, message = "Ngưỡng cảnh báo không được âm") Integer lowStockThreshold) { }
}
