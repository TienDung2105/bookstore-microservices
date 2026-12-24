package com.bookstore.api.common;

import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.*;

@Component
public class ServiceHttp {
  private final InternalHttp internal;
  private final Map<String, String> urls;

  public ServiceHttp(
      InternalHttp internal,
      @Value("${CATALOG_URL:http://catalog-service:8082}") String catalog,
      @Value("${CART_URL:http://cart-service:8083}") String cart,
      @Value("${ORDER_URL:http://order-service:8084}") String order,
      @Value("${INVENTORY_URL:http://inventory-service:8085}") String inventory,
      @Value("${PROMOTION_URL:http://promotion-service:8086}") String promotion,
      @Value("${REVIEW_URL:http://review-service:8087}") String review) {
    this.internal = internal;
    urls =
        Map.of(
            "catalog",
            catalog,
            "cart",
            cart,
            "order",
            order,
            "inventory",
            inventory,
            "promotion",
            promotion,
            "review",
            review);
  }

  public <T> T get(String service, String path, Class<T> type) {
    try {
      return internal.client(urls.get(service)).get().uri(path).retrieve().body(type);
    } catch (RestClientResponseException e) {
      throw failure(e);
    } catch (RestClientException e) {
      throw InternalHttp.unavailable(e);
    }
  }

  public <T> T post(String service, String path, Object body, Class<T> type) {
    try {
      return internal.client(urls.get(service)).post().uri(path).body(body).retrieve().body(type);
    } catch (RestClientResponseException e) {
      throw failure(e);
    } catch (RestClientException e) {
      throw InternalHttp.unavailable(e);
    }
  }

  private ApiException failure(RestClientResponseException e) {
    if (e.getStatusCode().is4xxClientError()) {
      String message = "Dịch vụ từ chối thao tác";
      try {
        message =
            new com.fasterxml.jackson.databind.ObjectMapper()
                .readTree(e.getResponseBodyAsString())
                .path("message")
                .asText(message);
      } catch (Exception ignored) {
      }
      return new ApiException(HttpStatus.valueOf(e.getStatusCode().value()), message);
    }
    return InternalHttp.unavailable(e);
  }
}
