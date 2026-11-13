package com.bookstore.api.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import org.junit.jupiter.api.Test;

class JwtServiceTest {

    private final JwtService jwtService =
            new JwtService(new JwtProperties("test-secret-test-secret-test-secret-123", 60, 30), Clock.systemUTC());
    private final CurrentUser user = new CurrentUser(7L, "a@example.com", CurrentUser.ROLE_CUSTOMER);

    @Test
    void accessTokenRoundTrip() {
        String token = jwtService.issueAccessToken(user);
        var claims = jwtService.parse(token, JwtService.TYPE_ACCESS).orElseThrow();
        assertThat(claims.user()).isEqualTo(user);
    }

    @Test
    void refreshTokenIsNotAcceptedAsAccessToken() {
        String refresh = jwtService.issueRefreshToken(user);
        assertThat(jwtService.parse(refresh, JwtService.TYPE_ACCESS)).isEmpty();
        assertThat(jwtService.parse(refresh, JwtService.TYPE_REFRESH)).isPresent();
    }

    @Test
    void tamperedTokenIsRejected() {
        String token = jwtService.issueAccessToken(user) + "x";
        assertThat(jwtService.parse(token, JwtService.TYPE_ACCESS)).isEmpty();
    }

    @Test
    void shortSecretIsRejected() {
        assertThatThrownBy(() -> new JwtService(new JwtProperties("short", 60, 30), Clock.systemUTC()))
                .isInstanceOf(IllegalStateException.class);
    }
}
