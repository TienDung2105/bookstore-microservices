package com.bookstore.api.feature.auth;

import com.bookstore.api.common.ApiResponse;
import com.bookstore.api.feature.auth.dto.AuthDtos.AuthResponse;
import com.bookstore.api.feature.auth.dto.AuthDtos.ForgotPasswordRequest;
import com.bookstore.api.feature.auth.dto.AuthDtos.LoginRequest;
import com.bookstore.api.feature.auth.dto.AuthDtos.RefreshRequest;
import com.bookstore.api.feature.auth.dto.AuthDtos.RegisterRequest;
import com.bookstore.api.feature.auth.dto.AuthDtos.ResetPasswordRequest;
import com.bookstore.api.feature.auth.dto.AuthDtos.UserInfo;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<UserInfo> register(@Valid @RequestBody RegisterRequest request) {
        return ApiResponse.ok("Đăng ký thành công", authService.register(request));
    }

    @PostMapping("/login")
    public ApiResponse<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return ApiResponse.ok("Đăng nhập thành công", authService.login(request));
    }

    @PostMapping("/refresh")
    public ApiResponse<AuthResponse> refresh(@Valid @RequestBody RefreshRequest request) {
        return ApiResponse.ok(authService.refresh(request.refreshToken()));
    }

    @PostMapping("/logout")
    public ApiResponse<Void> logout(@Valid @RequestBody RefreshRequest request,
                                    @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        String access = authorization != null && authorization.startsWith("Bearer ") ? authorization.substring(7) : null;
        authService.logout(request.refreshToken(), access);
        return ApiResponse.message("Đã đăng xuất");
    }

    @PostMapping("/forgot-password")
    public ApiResponse<Void> forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        authService.forgotPassword(request.email());
        return ApiResponse.message("Nếu email đã đăng ký, mã OTP sẽ được gửi trong ít phút");
    }

    @PostMapping("/reset-password")
    public ApiResponse<Void> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        authService.resetPassword(request);
        return ApiResponse.message("Đặt lại mật khẩu thành công");
    }
}
