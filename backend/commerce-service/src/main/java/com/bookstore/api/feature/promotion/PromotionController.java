package com.bookstore.api.feature.promotion;

import com.bookstore.api.common.ApiResponse;
import com.bookstore.api.common.PageResponse;
import com.bookstore.api.feature.promotion.PromotionDtos.DeleteResult;
import com.bookstore.api.feature.promotion.PromotionDtos.PromotionRequest;
import com.bookstore.api.feature.promotion.PromotionDtos.PromotionResponse;
import jakarta.validation.Valid;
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
@RequestMapping("/api/v1/admin/promotions")
public class PromotionController {

    private final PromotionService service;

    public PromotionController(PromotionService service) {
        this.service = service;
    }

    @GetMapping
    public ApiResponse<PageResponse<PromotionResponse>> search(@RequestParam(required = false) String q,
                                                               @RequestParam(required = false) String state,
                                                               @RequestParam(defaultValue = "0") int page,
                                                               @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.ok(service.search(q, state, page, size));
    }

    @PostMapping
    public ApiResponse<PromotionResponse> create(@Valid @RequestBody PromotionRequest request) {
        return ApiResponse.ok("Đã tạo khuyến mãi", service.create(request));
    }

    @PutMapping("/{id}")
    public ApiResponse<PromotionResponse> update(@PathVariable Long id, @Valid @RequestBody PromotionRequest request) {
        return ApiResponse.ok("Đã cập nhật khuyến mãi", service.update(id, request));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<DeleteResult> delete(@PathVariable Long id) {
        DeleteResult result = service.delete(id);
        return ApiResponse.ok(result.deleted() ? "Đã xóa khuyến mãi" : "Mã đã được sử dụng nên chỉ được tắt", result);
    }
}
