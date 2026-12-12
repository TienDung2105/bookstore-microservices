package com.bookstore.api.feature.auth;

import com.bookstore.api.common.ApiException;
import com.bookstore.api.domain.entity.UserEntity;
import com.bookstore.api.feature.auth.dto.AuthDtos.AuthResponse;
import com.bookstore.api.feature.auth.dto.AuthDtos.LoginRequest;
import com.bookstore.api.feature.auth.dto.AuthDtos.RegisterRequest;
import com.bookstore.api.feature.auth.dto.AuthDtos.ResetPasswordRequest;
import com.bookstore.api.feature.auth.dto.AuthDtos.UserInfo;
import com.bookstore.api.repository.RevokedTokenRepository;
import com.bookstore.api.repository.UserRepository;
import com.bookstore.api.security.CurrentUser;
import com.bookstore.api.security.JwtService;
import com.bookstore.api.security.JwtService.SessionClaims;
import java.time.Clock;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.Locale;
import java.util.Optional;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** UC11 Đăng ký, UC12 Đăng nhập, làm mới/thu hồi token và khôi phục mật khẩu bằng OTP. */
@Service
public class AuthService {

    static final Duration OTP_TTL = Duration.ofMinutes(10);
    static final int OTP_MAX_ATTEMPTS = 5;
    private static final String INVALID_LOGIN = "Email/SĐT hoặc mật khẩu không chính xác";

    private final UserRepository users;
    private final RevokedTokenRepository revokedTokens;
    private final PasswordResetCodeRepository resetCodes;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final Clock clock;
    private final PasswordResetDelivery delivery;
    private final SecureRandom random = new SecureRandom();

    public AuthService(UserRepository users, RevokedTokenRepository revokedTokens, PasswordResetCodeRepository resetCodes,
                       PasswordEncoder passwordEncoder, JwtService jwtService,
                       Clock clock, PasswordResetDelivery delivery) {
        this.users = users;
        this.revokedTokens = revokedTokens;
        this.resetCodes = resetCodes;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.clock = clock;
        this.delivery = delivery;
    }

    @Transactional
    public UserInfo register(RegisterRequest request) {
        if (!request.password().equals(request.confirmPassword())) {
            throw ApiException.badRequest("Mật khẩu xác nhận không khớp");
        }
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        if (users.existsByEmailIgnoreCase(email)) {
            throw ApiException.conflict("Email này đã được sử dụng");
        }
        UserEntity user = new UserEntity();
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        // Họ tên được bổ sung sau ở Hồ sơ cá nhân; tạm dùng phần trước @ của email.
        user.setFullName(email.substring(0, email.indexOf('@')));
        user.setRole(CurrentUser.ROLE_CUSTOMER);
        user.setActive(true);
        return toInfo(users.save(user));
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        String identifier = request.identifier().trim();
        Optional<UserEntity> found = identifier.contains("@")
                ? users.findByEmailIgnoreCase(identifier)
                : users.findByPhone(identifier);
        UserEntity user = found
                .filter(u -> passwordEncoder.matches(request.password(), u.getPasswordHash()))
                .orElseThrow(() -> ApiException.unauthorized(INVALID_LOGIN));
        if (!user.isActive()) {
            throw ApiException.forbidden("Tài khoản đã bị khóa, vui lòng liên hệ nhà sách");
        }
        return issueTokens(user);
    }

    @Transactional
    public AuthResponse refresh(String refreshToken) {
        SessionClaims claims = jwtService.parse(refreshToken, JwtService.TYPE_REFRESH)
                .filter(c -> !revokedTokens.existsById(c.id()))
                .orElseThrow(() -> ApiException.unauthorized("Phiên đăng nhập đã hết hạn"));
        UserEntity user = users.findById(claims.user().id())
                .filter(UserEntity::isActive)
                .orElseThrow(() -> ApiException.unauthorized("Tài khoản không còn hoạt động"));
        // Xoay vòng refresh token: token cũ chỉ dùng được một lần.
        if (revokedTokens.revokeIfAbsent(claims.id(), claims.expiresAt()) == 0) {
            throw ApiException.unauthorized("Phiên đăng nhập đã hết hạn");
        }
        return issueTokens(user);
    }

    @Transactional
    public void logout(String refreshToken, String accessToken) {
        jwtService.parse(refreshToken, JwtService.TYPE_REFRESH)
                .ifPresent(c -> revokedTokens.revokeIfAbsent(c.id(), c.expiresAt()));
        if (accessToken != null) {
            jwtService.parse(accessToken, JwtService.TYPE_ACCESS)
                    .ifPresent(c -> revokedTokens.revokeIfAbsent(c.id(), c.expiresAt()));
        }
    }

    /** Luôn trả cùng thông báo để không lộ email nào đã đăng ký. */
    @Transactional
    public void forgotPassword(String email) {
        delivery.requireConfigured();
        users.findByEmailIgnoreCase(email.trim()).filter(UserEntity::isActive).ifPresent(user -> {
            String code = String.format("%06d", random.nextInt(1_000_000));
            PasswordResetCodeEntity entity = new PasswordResetCodeEntity();
            entity.setUserId(user.getId());
            entity.setCodeHash(passwordEncoder.encode(code));
            entity.setExpiresAt(clock.instant().plus(OTP_TTL));
            resetCodes.save(entity);
            delivery.send(user.getEmail(), code);
        });
    }

    @Transactional(noRollbackFor = ApiException.class)
    public void resetPassword(ResetPasswordRequest request) {
        UserEntity user = users.findByEmailIgnoreCase(request.email().trim())
                .orElseThrow(() -> ApiException.badRequest("Mã OTP không hợp lệ hoặc đã hết hạn"));
        PasswordResetCodeEntity code = resetCodes.findFirstByUserIdOrderByCreatedAtDescIdDesc(user.getId())
                .filter(c -> !c.isUsed() && c.getExpiresAt().isAfter(clock.instant()) && c.getAttempts() < OTP_MAX_ATTEMPTS)
                .orElseThrow(() -> ApiException.badRequest("Mã OTP không hợp lệ hoặc đã hết hạn"));
        if (!passwordEncoder.matches(request.otp(), code.getCodeHash())) {
            code.setAttempts(code.getAttempts() + 1);
            resetCodes.save(code);
            throw ApiException.badRequest("Mã OTP không đúng");
        }
        code.setUsed(true);
        resetCodes.save(code);
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        users.save(user);
    }

    private AuthResponse issueTokens(UserEntity user) {
        CurrentUser principal = new CurrentUser(user.getId(), user.getEmail(), user.getRole());
        return new AuthResponse(jwtService.issueAccessToken(principal), jwtService.issueRefreshToken(principal),
                jwtService.accessTokenTtlSeconds(), toInfo(user));
    }

    static UserInfo toInfo(UserEntity user) {
        return new UserInfo(user.getId(), user.getEmail(), user.getFullName(), user.getPhone(), user.getRole());
    }
}
