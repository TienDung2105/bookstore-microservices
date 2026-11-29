package com.bookstore.api.internal;

import com.bookstore.api.common.InternalDtos.Account;
import com.bookstore.api.common.InternalDtos.AccountIds;
import com.bookstore.api.common.InternalDtos.Count;
import com.bookstore.api.common.InternalHttp;
import com.bookstore.api.security.CurrentUser;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class IdentityClient {
  private final RestClient client;

  public IdentityClient(InternalHttp internal, @Value("${app.internal.identity-url}") String url) {
    this.client = internal.client(url);
  }

  public Optional<CurrentUser> session(String authorization) {
    try {
      return Optional.ofNullable(
          client
              .get()
              .uri("/internal/session")
              .header(HttpHeaders.AUTHORIZATION, authorization)
              .retrieve()
              .body(CurrentUser.class));
    } catch (HttpClientErrorException.Unauthorized ex) {
      return Optional.empty();
    } catch (RestClientException ex) {
      throw InternalHttp.unavailable(ex);
    }
  }

  public Optional<Account> account(Long id) {
    return accounts(List.of(id)).stream().findFirst();
  }

  public List<Account> accounts(List<Long> ids) {
    if (ids.isEmpty()) {
      return List.of();
    }
    try {
      return Objects.requireNonNull(
          client
              .post()
              .uri("/internal/accounts")
              .body(new AccountIds(ids))
              .retrieve()
              .body(new ParameterizedTypeReference<List<Account>>() {}));
    } catch (RestClientException ex) {
      throw InternalHttp.unavailable(ex);
    }
  }

  public long customerCount(Instant from, Instant to) {
    try {
      return client
          .get()
          .uri(
              builder ->
                  builder
                      .path("/internal/customers/count")
                      .queryParam("from", from.toString())
                      .queryParam("to", to.toString())
                      .build())
          .retrieve()
          .body(Count.class)
          .count();
    } catch (RestClientException ex) {
      throw InternalHttp.unavailable(ex);
    }
  }
}
