package com.bookstore.api.feature.inventory;

import com.bookstore.api.common.ApiException;
import com.bookstore.api.common.PageResponse;
import com.bookstore.api.domain.entity.BookEntity;
import com.bookstore.api.feature.inventory.InventoryDtos.InventoryItem;
import com.bookstore.api.feature.inventory.InventoryDtos.InventorySummary;
import com.bookstore.api.feature.inventory.InventoryDtos.UpdateInventoryRequest;
import java.math.BigDecimal;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** UC18 Quản lý tồn kho và giá: tra cứu theo tên/ISBN, cảnh báo sắp hết, nhập/xuất kho, đổi giá. */
@Service
public class InventoryService {

    private final InventoryRepository books;

    public InventoryService(InventoryRepository books) {
        this.books = books;
    }

    @Transactional(readOnly = true)
    public PageResponse<InventoryItem> search(String q, String level, int page, int size) {
        String keyword = q == null || q.isBlank() ? null : q.trim();
        String levelFilter = level == null || level.isBlank() || "ALL".equalsIgnoreCase(level) ? null : level.trim().toUpperCase();
        if (levelFilter != null && !levelFilter.equals("LOW") && !levelFilter.equals("OUT")) {
            throw ApiException.badRequest("Bộ lọc tồn kho không hợp lệ");
        }
        var result = books.search(keyword, levelFilter, PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100)));
        return PageResponse.of(result, InventoryService::toItem);
    }

    @Transactional(readOnly = true)
    public InventorySummary summary() {
        return new InventorySummary(books.countTracked(), books.sumStock(), books.countLowStock(), books.countOutOfStock());
    }

    @Transactional(readOnly = true)
    public InventoryItem findByIsbn(String isbn) {
        String normalized = isbn == null ? "" : isbn.replace("-", "").trim();
        return books.findByIsbn(normalized).map(InventoryService::toItem)
                .orElseThrow(() -> ApiException.notFound("Không tìm thấy sách có ISBN " + normalized));
    }

    @Transactional
    public InventoryItem update(Long bookId, UpdateInventoryRequest r) {
        if (r.stock() != null && r.adjustment() != null) {
            throw ApiException.badRequest("Chỉ nhập số tồn mới hoặc số lượng điều chỉnh, không nhập cả hai");
        }
        BookEntity book = books.findForUpdate(bookId).orElseThrow(() -> ApiException.notFound("Sách không tồn tại"));
        if (r.stock() != null) {
            book.setStock(r.stock());
        }
        if (r.adjustment() != null) {
            int next = book.getStock() + r.adjustment();
            if (next < 0) {
                throw ApiException.badRequest("Không thể xuất " + Math.abs(r.adjustment()) + " cuốn, tồn kho hiện chỉ còn " + book.getStock());
            }
            book.setStock(next);
        }
        BigDecimal price = r.price() != null ? r.price() : book.getPrice();
        BigDecimal listPrice = r.listPrice() != null ? r.listPrice() : book.getListPrice();
        if (listPrice != null && listPrice.compareTo(price) < 0) {
            throw ApiException.badRequest("Giá bìa phải lớn hơn hoặc bằng giá bán");
        }
        book.setPrice(price);
        book.setListPrice(listPrice);
        if (r.lowStockThreshold() != null) {
            book.setLowStockThreshold(r.lowStockThreshold());
        }
        return toItem(books.save(book));
    }

    static String level(BookEntity b) {
        if (b.getStock() == 0) {
            return "OUT";
        }
        return b.getStock() <= b.getLowStockThreshold() ? "LOW" : "OK";
    }

    static InventoryItem toItem(BookEntity b) {
        return new InventoryItem(b.getId(), b.getIsbn(), b.getTitle(), b.getAuthor(), b.getImageUrl(), b.getPrice(),
                b.getListPrice(), b.getStock(), b.getLowStockThreshold(), b.getStatus(), level(b), b.getUpdatedAt());
    }
}
