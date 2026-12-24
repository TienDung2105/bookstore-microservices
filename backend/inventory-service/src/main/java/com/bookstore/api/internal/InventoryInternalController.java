package com.bookstore.api.internal;

import com.bookstore.api.common.*;
import com.bookstore.api.common.WorkflowDtos.*;
import com.bookstore.api.feature.inventory.StockService;
import java.util.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/internal/inventory")
public class InventoryInternalController {
  private final StockService stock;

  public InventoryInternalController(StockService stock) {
    this.stock = stock;
  }

  @GetMapping("/stocks")
  public List<BookClient.Stock> stocks() {
    return stock.stocks();
  }

  public record SetStock(Long bookId, int stock, Integer lowStockThreshold) {}

  @PostMapping("/set")
  public void set(@RequestBody SetStock r) {
    stock.set(r.bookId(), r.stock(), r.lowStockThreshold());
  }

  @PostMapping("/reserve")
  public void reserve(@RequestBody StockRequest r) {
    stock.reserve(r);
  }

  @PostMapping("/release")
  public void release(@RequestBody Key r) {
    stock.release(r.key());
  }
}
