package com.bookstore.api.controller;

import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HealthController {
  private final com.bookstore.api.feature.inventory.StockService stock;
  public HealthController(com.bookstore.api.feature.inventory.StockService stock) { this.stock=stock; }

  @GetMapping("/api/v1/health")
  public Map<String, String> health() {
    if (!stock.initialized()) throw new com.bookstore.api.common.ApiException(org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE,"Đang đồng bộ số tồn khởi tạo");
    return Map.of("status", "ok");
  }
}
