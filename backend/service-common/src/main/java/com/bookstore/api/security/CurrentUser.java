package com.bookstore.api.security;

/**
 * Người dùng đã xác thực, lấy từ JWT. Controller nhận qua @AuthenticationPrincipal,
 * service chỉ nhận userId nên có thể kiểm thử độc lập với JWT.
 */
public record CurrentUser(Long id, String email, String role) {

    public static final String ROLE_CUSTOMER = "CUSTOMER";
    public static final String ROLE_ADMIN = "ADMIN";

    public boolean isAdmin() {
        return ROLE_ADMIN.equals(role);
    }
}
