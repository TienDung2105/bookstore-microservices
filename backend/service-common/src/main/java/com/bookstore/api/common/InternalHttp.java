package com.bookstore.api.common;

import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class InternalHttp {
    public static final String HEADER = "X-Bookstore-Internal-Key";

    private final String secret;

    public InternalHttp(@Value("${app.internal.secret}") String secret) {
        if (secret.isBlank() || secret.length() < 32) {
            throw new IllegalArgumentException("INTERNAL_SECRET must contain at least 32 characters");
        }
        this.secret = secret;
    }

    public void requireKey(String candidate) {
        if (candidate == null || !MessageDigest.isEqual(secret.getBytes(StandardCharsets.UTF_8),
                candidate.getBytes(StandardCharsets.UTF_8))) {
            throw ApiException.forbidden("Yêu cầu nội bộ không hợp lệ");
        }
    }

    public RestClient client(String baseUrl) {
        var http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build();
        var factory = new JdkClientHttpRequestFactory(http);
        factory.setReadTimeout(Duration.ofSeconds(4));
        return RestClient.builder().baseUrl(baseUrl).requestFactory(factory).defaultHeader(HEADER, secret).build();
    }

    public static ApiException unavailable(RestClientException cause) {
        var error = new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "Dịch vụ liên quan tạm thời không khả dụng");
        error.initCause(cause);
        return error;
    }
}
