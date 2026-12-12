package com.bookstore.api.feature.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.bookstore.api.common.ApiException;
import com.bookstore.api.domain.entity.UserEntity;
import com.bookstore.api.feature.auth.dto.AuthDtos.LoginRequest;
import com.bookstore.api.feature.auth.dto.AuthDtos.RegisterRequest;
import com.bookstore.api.feature.auth.dto.AuthDtos.ResetPasswordRequest;
import com.bookstore.api.repository.RevokedTokenRepository;
import com.bookstore.api.repository.UserRepository;
import com.bookstore.api.security.CurrentUser;
import com.bookstore.api.security.JwtProperties;
import com.bookstore.api.security.JwtService;
import java.time.Instant;
import java.time.Clock;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock UserRepository users;
    @Mock PasswordResetDelivery delivery;
    @Mock RevokedTokenRepository revokedTokens;
    @Mock PasswordResetCodeRepository resetCodes;

    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(4);
    private final JwtService jwtService = new JwtService(new JwtProperties("test-secret-test-secret-test-secret-123", 60, 30), Clock.systemUTC());
    private AuthService service;

    @BeforeEach
    void setUp() {
        service = new AuthService(users, revokedTokens, resetCodes, encoder, jwtService, Clock.systemUTC(), delivery);
    }

    private UserEntity user(boolean active) {
        UserEntity u = new UserEntity();
        u.setId(1L);
        u.setEmail("ban@nhanam.vn");
        u.setFullName("Bạn Đọc");
        u.setPhone("0912345678");
        u.setPasswordHash(encoder.encode("sachhay2026"));
        u.setRole(CurrentUser.ROLE_CUSTOMER);
        u.setActive(active);
        return u;
    }

    @Test
    void registerRejectsMismatchedConfirmation() {
        assertThatThrownBy(() -> service.register(new RegisterRequest("a@b.vn", "sachhay2026", "khac2026x")))
                .isInstanceOf(ApiException.class).hasMessageContaining("không khớp");
    }

    @Test
    void registerRejectsDuplicateEmail() {
        when(users.existsByEmailIgnoreCase("a@b.vn")).thenReturn(true);
        assertThatThrownBy(() -> service.register(new RegisterRequest("A@b.vn", "sachhay2026", "sachhay2026")))
                .isInstanceOf(ApiException.class)
                .extracting(e -> ((ApiException) e).getStatus()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void registerCreatesCustomerWithHashedPassword() {
        when(users.save(any())).thenAnswer(inv -> inv.getArgument(0));
        var info = service.register(new RegisterRequest("Ban.Doc@Nhanam.vn", "sachhay2026", "sachhay2026"));
        assertThat(info.email()).isEqualTo("ban.doc@nhanam.vn");
        assertThat(info.fullName()).isEqualTo("ban.doc");
        assertThat(info.role()).isEqualTo(CurrentUser.ROLE_CUSTOMER);
    }

    @Test
    void loginByPhoneIssuesTokens() {
        when(users.findByPhone("0912345678")).thenReturn(Optional.of(user(true)));
        var response = service.login(new LoginRequest("0912345678", "sachhay2026"));
        assertThat(jwtService.parse(response.accessToken(), JwtService.TYPE_ACCESS)).isPresent();
        assertThat(response.user().role()).isEqualTo(CurrentUser.ROLE_CUSTOMER);
    }

    @Test
    void loginWithWrongPasswordFails() {
        when(users.findByEmailIgnoreCase("ban@nhanam.vn")).thenReturn(Optional.of(user(true)));
        assertThatThrownBy(() -> service.login(new LoginRequest("ban@nhanam.vn", "sai-mat-khau1")))
                .isInstanceOf(ApiException.class)
                .extracting(e -> ((ApiException) e).getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void lockedAccountCannotLogin() {
        when(users.findByEmailIgnoreCase("ban@nhanam.vn")).thenReturn(Optional.of(user(false)));
        assertThatThrownBy(() -> service.login(new LoginRequest("ban@nhanam.vn", "sachhay2026")))
                .isInstanceOf(ApiException.class)
                .extracting(e -> ((ApiException) e).getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void refreshRotatesTokenAndRevokesOldOne() {
        String refresh = jwtService.issueRefreshToken(new CurrentUser(1L, "ban@nhanam.vn", CurrentUser.ROLE_CUSTOMER));
        when(users.findById(1L)).thenReturn(Optional.of(user(true)));
        when(revokedTokens.revokeIfAbsent(any(), any())).thenReturn(1);
        var response = service.refresh(refresh);
        assertThat(response.refreshToken()).isNotEqualTo(refresh);
        verify(revokedTokens).revokeIfAbsent(anyString(), any(Instant.class));
    }

    @Test
    void accessTokenCannotBeUsedToRefresh() {
        String access = jwtService.issueAccessToken(new CurrentUser(1L, "ban@nhanam.vn", CurrentUser.ROLE_CUSTOMER));
        assertThatThrownBy(() -> service.refresh(access)).isInstanceOf(ApiException.class);
    }

    @Test
    void wrongOtpIncreasesAttemptsAndDoesNotChangePassword() {
        UserEntity u = user(true);
        PasswordResetCodeEntity code = new PasswordResetCodeEntity();
        code.setUserId(1L);
        code.setCodeHash(encoder.encode("123456"));
        code.setExpiresAt(Instant.now().plusSeconds(300));
        when(users.findByEmailIgnoreCase("ban@nhanam.vn")).thenReturn(Optional.of(u));
        when(resetCodes.findFirstByUserIdOrderByCreatedAtDescIdDesc(1L)).thenReturn(Optional.of(code));
        assertThatThrownBy(() -> service.resetPassword(new ResetPasswordRequest("ban@nhanam.vn", "000000", "matkhaumoi1")))
                .isInstanceOf(ApiException.class);
        assertThat(code.getAttempts()).isEqualTo(1);
        verify(users, never()).save(any());
    }

    @Test
    void correctOtpResetsPassword() {
        UserEntity u = user(true);
        PasswordResetCodeEntity code = new PasswordResetCodeEntity();
        code.setUserId(1L);
        code.setCodeHash(encoder.encode("123456"));
        code.setExpiresAt(Instant.now().plusSeconds(300));
        when(users.findByEmailIgnoreCase("ban@nhanam.vn")).thenReturn(Optional.of(u));
        when(resetCodes.findFirstByUserIdOrderByCreatedAtDescIdDesc(1L)).thenReturn(Optional.of(code));
        service.resetPassword(new ResetPasswordRequest("ban@nhanam.vn", "123456", "matkhaumoi1"));
        assertThat(code.isUsed()).isTrue();
        assertThat(encoder.matches("matkhaumoi1", u.getPasswordHash())).isTrue();
    }
}
