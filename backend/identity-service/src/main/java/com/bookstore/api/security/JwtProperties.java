package com.bookstore.api.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Cấu hình JWT: secret tối thiểu 32 ký tự, thời hạn access token và refresh token.
 */
@ConfigurationProperties(prefix = "app.jwt")
public record JwtProperties(String secret, long expirationMinutes, long refreshExpirationDays) {

    public JwtProperties {
        if (expirationMinutes <= 0) {
            expirationMinutes = 60;
        }
        if (refreshExpirationDays <= 0) {
            refreshExpirationDays = 30;
        }
    }
}
