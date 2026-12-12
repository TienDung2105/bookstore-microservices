package com.bookstore.api.feature.profile;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;

public final class ProfileDtos {

    private ProfileDtos() { }

    public record ProfileResponse(Long id, String email, String fullName, String phone, String role, Instant createdAt, String address) { }

    public record UpdateProfileRequest(
            @NotBlank(message = "Vui lòng nhập họ tên") @Size(max = 120, message = "Họ tên tối đa 120 ký tự") String fullName,
            @NotBlank(message = "Vui lòng nhập email") @Email(message = "Email không đúng định dạng") @Size(max = 254) String email,
            @Pattern(regexp = "^$|^(0|\\+84)\\d{9,10}$", message = "Số điện thoại không hợp lệ") String phone,
            @Size(max = 500) String address) {
        public UpdateProfileRequest(String fullName, String email, String phone) {
            this(fullName, email, phone, null);
        }
    }

    public record ChangePasswordRequest(
            @NotBlank(message = "Vui lòng nhập mật khẩu hiện tại") String currentPassword,
            @NotBlank(message = "Vui lòng nhập mật khẩu mới")
            @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).{8,72}$", message = "Mật khẩu tối thiểu 8 ký tự, gồm cả chữ và số")
            String newPassword) { }
}
