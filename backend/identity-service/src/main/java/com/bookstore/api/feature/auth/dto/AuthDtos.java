package com.bookstore.api.feature.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Request/response của luồng xác thực. */
public final class AuthDtos {

    private AuthDtos() { }

    public static final String PASSWORD_RULE = "^(?=.*[A-Za-z])(?=.*\\d).{8,72}$";
    public static final String PASSWORD_MESSAGE = "Mật khẩu tối thiểu 8 ký tự, gồm cả chữ và số";

    public record RegisterRequest(
            @NotBlank(message = "Vui lòng nhập email") @Email(message = "Email không đúng định dạng") @Size(max = 254) String email,
            @NotBlank(message = "Vui lòng nhập mật khẩu") @Pattern(regexp = PASSWORD_RULE, message = PASSWORD_MESSAGE) String password,
            @NotBlank(message = "Vui lòng xác nhận mật khẩu") String confirmPassword) { }

    public record LoginRequest(
            @NotBlank(message = "Vui lòng nhập email hoặc số điện thoại") String identifier,
            @NotBlank(message = "Vui lòng nhập mật khẩu") String password) { }

    public record RefreshRequest(@NotBlank(message = "Thiếu refresh token") String refreshToken) { }

    public record ForgotPasswordRequest(
            @NotBlank(message = "Vui lòng nhập email") @Email(message = "Email không đúng định dạng") String email) { }

    public record ResetPasswordRequest(
            @NotBlank(message = "Vui lòng nhập email") @Email(message = "Email không đúng định dạng") String email,
            @NotBlank(message = "Vui lòng nhập mã OTP") @Pattern(regexp = "^\\d{6}$", message = "Mã OTP gồm 6 chữ số") String otp,
            @NotBlank(message = "Vui lòng nhập mật khẩu mới") @Pattern(regexp = PASSWORD_RULE, message = PASSWORD_MESSAGE) String newPassword) { }

    public record UserInfo(Long id, String email, String fullName, String phone, String role) { }

    public record AuthResponse(String accessToken, String refreshToken, long expiresIn, UserInfo user) { }
}
