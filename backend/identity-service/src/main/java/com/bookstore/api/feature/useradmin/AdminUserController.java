package com.bookstore.api.feature.useradmin;

import com.bookstore.api.common.ApiResponse;
import com.bookstore.api.common.PageResponse;
import com.bookstore.api.feature.useradmin.AdminUserDtos.UpdateStatusRequest;
import com.bookstore.api.feature.useradmin.AdminUserDtos.UserDetail;
import com.bookstore.api.feature.useradmin.AdminUserDtos.UserSummary;
import com.bookstore.api.security.CurrentUser;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/users")
public class AdminUserController {

    private final AdminUserService service;

    public AdminUserController(AdminUserService service) {
        this.service = service;
    }

    @GetMapping
    public ApiResponse<PageResponse<UserSummary>> search(@RequestParam(required = false) String q,
                                                         @RequestParam(required = false) String role,
                                                         @RequestParam(required = false) Boolean active,
                                                         @RequestParam(defaultValue = "0") int page,
                                                         @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.ok(service.search(q, role, active, page, size));
    }

    @GetMapping("/{id}")
    public ApiResponse<UserDetail> get(@PathVariable Long id) {
        return ApiResponse.ok(service.get(id));
    }

    @PatchMapping("/{id}/status")
    public ApiResponse<UserSummary> updateStatus(@AuthenticationPrincipal CurrentUser admin, @PathVariable Long id,
                                                 @Valid @RequestBody UpdateStatusRequest request) {
        var result = service.updateStatus(admin.id(), id, request.active());
        return ApiResponse.ok(request.active() ? "Đã mở khóa tài khoản" : "Đã khóa tài khoản", result);
    }
}
