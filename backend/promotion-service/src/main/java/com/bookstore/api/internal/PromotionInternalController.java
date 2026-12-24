package com.bookstore.api.internal;

import com.bookstore.api.common.WorkflowDtos.*;
import com.bookstore.api.feature.promotion.PromotionUsageService;
import java.math.BigDecimal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/internal/promotions")
public class PromotionInternalController {
  private final PromotionUsageService usage;

  public PromotionInternalController(PromotionUsageService usage) {
    this.usage = usage;
  }

  public record Quote(String code, BigDecimal subtotal) {}

  @PostMapping("/quote")
  public Discount quote(@RequestBody Quote r) {
    return usage.quote(r.code(), r.subtotal());
  }

  @PostMapping("/reserve")
  public Discount reserve(@RequestBody PromotionUse r) {
    return usage.reserve(r);
  }

  @PostMapping("/release")
  public void release(@RequestBody Key r) {
    usage.release(r.key());
  }
}
