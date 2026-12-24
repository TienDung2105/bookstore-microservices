package com.bookstore.api.common;

import java.math.BigDecimal;
import java.util.*;

public final class WorkflowDtos {
  private WorkflowDtos() {}

  public record Quantity(Long bookId, int quantity) {}

  public record CartSnapshot(Long userId, String key, List<Quantity> items) {}

  public record StockRequest(String key, List<Quantity> items) {}

  public record PromotionUse(String key, String code, BigDecimal subtotal) {}

  public record Discount(
      String code, String name, BigDecimal discount, boolean applied, String message) {}

  public record Key(String key) {}

  public record Rating(Long bookId, double average, long total) {}
}
