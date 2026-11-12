package com.bookstore.api.internal;

import com.bookstore.api.common.InternalDtos.Count;
import com.bookstore.api.common.InternalHttp;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class CommerceClient {
    private final RestClient client;

    public CommerceClient(InternalHttp internal, @Value("${app.internal.commerce-url}") String url) {
        this.client = internal.client(url);
    }

    public long orderCount(Long userId) {
        try {
            return client.get().uri("/internal/users/{id}/order-count", userId)
                    .retrieve().body(Count.class).count();
        } catch (RestClientException ex) {
            throw InternalHttp.unavailable(ex);
        }
    }
}
