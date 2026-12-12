package com.bookstore.api.feature.inventory;

import com.bookstore.api.common.ApiResponse;
import com.bookstore.api.common.PageResponse;
import com.bookstore.api.feature.inventory.InventoryDtos.InventoryItem;
import com.bookstore.api.feature.inventory.InventoryDtos.InventorySummary;
import com.bookstore.api.feature.inventory.InventoryDtos.UpdateInventoryRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/inventory")
public class InventoryController {

    private final InventoryService service;

    public InventoryController(InventoryService service) {
        this.service = service;
    }

    @GetMapping
    public ApiResponse<PageResponse<InventoryItem>> search(@RequestParam(required = false) String q,
                                                           @RequestParam(required = false) String level,
                                                           @RequestParam(defaultValue = "0") int page,
                                                           @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.ok(service.search(q, level, page, size));
    }

    @GetMapping("/summary")
    public ApiResponse<InventorySummary> summary() {
        return ApiResponse.ok(service.summary());
    }

    @GetMapping("/isbn/{isbn}")
    public ApiResponse<InventoryItem> byIsbn(@PathVariable String isbn) {
        return ApiResponse.ok(service.findByIsbn(isbn));
    }

    @PatchMapping("/{bookId}")
    public ApiResponse<InventoryItem> update(@PathVariable Long bookId, @Valid @RequestBody UpdateInventoryRequest request) {
        return ApiResponse.ok("Đã cập nhật tồn kho", service.update(bookId, request));
    }
}
