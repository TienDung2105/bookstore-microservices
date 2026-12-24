package com.bookstore.api.feature.orderadmin;

import com.bookstore.api.common.ApiResponse;
import com.bookstore.api.common.PageResponse;
import com.bookstore.api.feature.orderadmin.AdminOrderDtos.AdminOrderDetail;
import com.bookstore.api.feature.orderadmin.AdminOrderDtos.AdminOrderSummary;
import com.bookstore.api.feature.orderadmin.AdminOrderDtos.StatusCounts;
import com.bookstore.api.feature.orderadmin.AdminOrderDtos.UpdateStatusRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/orders")
public class AdminOrderController {

    private final AdminOrderService service;

    public AdminOrderController(AdminOrderService service) {
        this.service = service;
    }

    @GetMapping
    public ApiResponse<PageResponse<AdminOrderSummary>> search(@RequestParam(required = false) String status,
                                                               @RequestParam(required = false) String q,
                                                               @RequestParam(defaultValue = "0") int page,
                                                               @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.ok(service.search(status, q, page, size));
    }

    @GetMapping("/counts")
    public ApiResponse<StatusCounts> counts() {
        return ApiResponse.ok(service.counts());
    }

    @GetMapping("/{id}")
    public ApiResponse<AdminOrderDetail> get(@PathVariable Long id) {
        return ApiResponse.ok(service.get(id));
    }

    @PatchMapping("/{id}/status")
    public ApiResponse<AdminOrderDetail> updateStatus(@PathVariable Long id, @Valid @RequestBody UpdateStatusRequest request) {
        return ApiResponse.ok("Đã cập nhật trạng thái đơn hàng", service.updateStatus(id, request.status(), request.reason()));
    }
}
