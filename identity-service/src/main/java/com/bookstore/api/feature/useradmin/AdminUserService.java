package com.bookstore.api.feature.useradmin;

import com.bookstore.api.common.ApiException;
import com.bookstore.api.common.PageResponse;
import com.bookstore.api.domain.entity.UserEntity;
import com.bookstore.api.internal.CommerceClient;
import com.bookstore.api.feature.useradmin.AdminUserDtos.UserDetail;
import com.bookstore.api.feature.useradmin.AdminUserDtos.UserSummary;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** UC16 Quản lý tài khoản: tìm kiếm, xem chi tiết, khóa/mở khóa. */
@Service
public class AdminUserService {

    private final AdminUserRepository users;

    private final CommerceClient commerce;

    public AdminUserService(AdminUserRepository users, CommerceClient commerce) {
        this.commerce = commerce;
        this.users = users;
    }

    @Transactional(readOnly = true)
    public PageResponse<UserSummary> search(String q, String role, Boolean active, int page, int size) {
        String keyword = q == null || q.isBlank() ? null : q.trim();
        String roleFilter = role == null || role.isBlank() ? null : role.trim().toUpperCase();
        var result = users.search(keyword, roleFilter, active, PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100)));
        return PageResponse.of(result, AdminUserService::toSummary);
    }

    @Transactional(readOnly = true)
    public UserDetail get(Long id) {
        UserEntity u = load(id);
        return new UserDetail(u.getId(), u.getEmail(), u.getFullName(), u.getPhone(), u.getRole(), u.isActive(),
                u.getCreatedAt(), u.getUpdatedAt(), commerce.orderCount(id));
    }

    @Transactional
    public UserSummary updateStatus(Long adminId, Long id, boolean active) {
        if (adminId.equals(id)) {
            throw ApiException.badRequest("Không thể khóa hoặc mở khóa chính tài khoản đang đăng nhập");
        }
        UserEntity u = load(id);
        u.setActive(active);
        return toSummary(users.save(u));
    }

    private UserEntity load(Long id) {
        return users.findById(id).orElseThrow(() -> ApiException.notFound("Tài khoản không tồn tại"));
    }

    private static UserSummary toSummary(UserEntity u) {
        return new UserSummary(u.getId(), u.getEmail(), u.getFullName(), u.getPhone(), u.getRole(), u.isActive(), u.getCreatedAt());
    }
}
