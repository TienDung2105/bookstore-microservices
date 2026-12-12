package com.bookstore.api.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.bookstore.api.domain.entity.UserEntity;
import com.bookstore.api.repository.RevokedTokenRepository;
import com.bookstore.api.repository.UserRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AccessSessionServiceTest {
    @Mock UserRepository users;
    @Mock RevokedTokenRepository revokedTokens;

    @Test
    void alreadyIssuedAccessTokenStopsWorkingWhenAccountIsLocked() {
        Clock clock = Clock.fixed(Instant.parse("2026-12-11T00:00:00Z"), ZoneOffset.UTC);
        JwtService jwt = new JwtService(new JwtProperties("test-secret-test-secret-test-secret-123", 60, 30), clock);
        AccessSessionService sessions = new AccessSessionService(jwt, revokedTokens, users);
        var principal = new CurrentUser(1L, "customer@example.test", CurrentUser.ROLE_CUSTOMER);
        String token = jwt.issueAccessToken(principal);
        var user = new UserEntity();
        user.setId(principal.id());
        user.setEmail(principal.email());
        when(users.findById(1L)).thenReturn(Optional.of(user));

        assertThat(sessions.authenticate(token)).contains(principal);

        user.setActive(false);
        assertThat(sessions.authenticate(token)).isEmpty();
    }
}
