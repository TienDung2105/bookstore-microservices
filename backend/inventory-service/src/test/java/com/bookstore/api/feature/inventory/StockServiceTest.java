package com.bookstore.api.feature.inventory;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.bookstore.api.common.*;
import com.bookstore.api.common.WorkflowDtos.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.*;
import org.junit.jupiter.api.*;
import org.springframework.jdbc.core.JdbcTemplate;

class StockServiceTest {
  JdbcTemplate db;
  StockService stock;
  ObjectMapper json;

  @BeforeEach
  void init() {
    db = mock(JdbcTemplate.class);
    json = new ObjectMapper();
    stock = new StockService(db, mock(BookClient.class), json);
  }

  @Test
  void repeatReservationDoesNotSubtractAgain() throws Exception {
    var items = List.of(new Quantity(1L, 2));
    when(db.queryForList("select * from stock_reservations where key=?", "test"))
        .thenReturn(
            List.of(Map.of("state", "RESERVED", "payload", json.writeValueAsString(items))));
    stock.reserve(new StockRequest("test", items));
    verify(db, never()).update(startsWith("update stocks"), any(), any(), any());
  }

  @Test
  void releasedReservationCannotBeReused() {
    when(db.queryForList("select * from stock_reservations where key=?", "test"))
        .thenReturn(List.of(Map.of("state", "RELEASED", "payload", "[]")));
    assertThatThrownBy(() -> stock.reserve(new StockRequest("test", List.of(new Quantity(1L, 1)))))
        .isInstanceOf(ApiException.class);
  }

  @Test
  void duplicateBookIdsAreRejected() {
    assertThatThrownBy(
            () ->
                stock.reserve(
                    new StockRequest("test", List.of(new Quantity(1L, 1), new Quantity(1L, 2)))))
        .isInstanceOf(ApiException.class);
    verifyNoInteractions(db);
  }

  @Test
  void doubleReleaseDoesNotRestoreTwice() {
    when(db.queryForList("select * from stock_reservations where key=?", "test"))
        .thenReturn(List.of(Map.of("state", "RELEASED", "payload", "[]")));
    stock.release("test");
    verify(db, never()).update(startsWith("update stocks"), any(), any());
  }

  @Test
  void invalidStockDoesNotWrite() {
    assertThatThrownBy(() -> stock.set(1L, -1, null)).isInstanceOf(ApiException.class);
    verifyNoInteractions(db);
  }
}
