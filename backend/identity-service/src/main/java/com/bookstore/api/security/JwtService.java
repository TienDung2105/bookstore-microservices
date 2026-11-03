package com.bookstore.api.security;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jose.crypto.MACVerifier;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import java.nio.charset.StandardCharsets;
import java.text.ParseException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
public class JwtService {
    public static final String TYPE_ACCESS = "access";
    public static final String TYPE_REFRESH = "refresh";

    private final byte[] key;
    private final JwtProperties properties;
    private final Clock clock;

    public JwtService(JwtProperties properties, Clock clock) {
        if (properties.secret() == null || properties.secret().length() < 32) {
            throw new IllegalStateException("JWT_SECRET phải có ít nhất 32 ký tự");
        }
        this.key = properties.secret().getBytes(StandardCharsets.UTF_8);
        this.properties = properties;
        this.clock = clock;
    }

    public String issueAccessToken(CurrentUser user) {
        return issue(user, TYPE_ACCESS, Duration.ofMinutes(properties.expirationMinutes()));
    }

    public String issueRefreshToken(CurrentUser user) {
        return issue(user, TYPE_REFRESH, Duration.ofDays(properties.refreshExpirationDays()));
    }

    public long accessTokenTtlSeconds() {
        return properties.expirationMinutes() * 60;
    }

    private String issue(CurrentUser user, String type, Duration ttl) {
        Instant now = clock.instant();
        var claims = new JWTClaimsSet.Builder().jwtID(UUID.randomUUID().toString())
                .subject(String.valueOf(user.id())).claim("email", user.email()).claim("role", user.role())
                .claim("typ", type).issueTime(Date.from(now)).expirationTime(Date.from(now.plus(ttl))).build();
        var jwt = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256), claims);
        try {
            jwt.sign(new MACSigner(key));
            return jwt.serialize();
        } catch (JOSEException ex) {
            throw new IllegalStateException("Không thể tạo token", ex);
        }
    }

    public Optional<SessionClaims> parse(String token, String expectedType) {
        try {
            var jwt = SignedJWT.parse(token);
            if (!JWSAlgorithm.HS256.equals(jwt.getHeader().getAlgorithm()) || !jwt.verify(new MACVerifier(key))) {
                return Optional.empty();
            }
            var claims = jwt.getJWTClaimsSet();
            Date expiration = claims.getExpirationTime();
            String id = claims.getJWTID();
            if (id == null || expiration == null || !expiration.toInstant().isAfter(clock.instant())
                    || !expectedType.equals(claims.getStringClaim("typ"))) {
                return Optional.empty();
            }
            var user = new CurrentUser(Long.valueOf(claims.getSubject()), claims.getStringClaim("email"),
                    claims.getStringClaim("role"));
            return Optional.of(new SessionClaims(id, expiration.toInstant(), user));
        } catch (JOSEException | ParseException | IllegalArgumentException ex) {
            return Optional.empty();
        }
    }

    public record SessionClaims(String id, Instant expiresAt, CurrentUser user) { }
}
