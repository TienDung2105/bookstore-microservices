package com.bookstore.api.feature.order;

import com.bookstore.api.common.*;
import com.bookstore.api.domain.entity.*;
import com.bookstore.api.feature.order.OrderDtos.*;
import java.util.*;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderService {
  public static final String PENDING = "PENDING";
  private final CustomerOrderRepository orders;
  private final OrderWorkflow workflow;

  public OrderService(CustomerOrderRepository orders, OrderWorkflow workflow) {
    this.orders = orders;
    this.workflow = workflow;
  }

  public OrderPreview preview(Long user, String code) {
    return workflow.preview(user, code);
  }

  public OrderDetail checkout(Long user, CheckoutRequest request, String key) {
    return workflow.checkout(user, request, key);
  }

  @Transactional(readOnly = true)
  public long countForCustomer(Long user) {
    return orders.countByUserId(user);
  }

  @Transactional(readOnly = true)
  public PageResponse<OrderSummary> list(Long user, String status, int page, int size) {
    return PageResponse.of(
        orders.findMine(
            user,
            status == null || status.isBlank() ? null : status.toUpperCase(),
            PageRequest.of(Math.max(0, page), Math.max(1, Math.min(size, 50)))),
        OrderService::toSummary);
  }

  @Transactional(readOnly = true)
  public OrderDetail get(Long user, Long id) {
    return toDetail(
        orders
            .findByIdAndUserId(id, user)
            .orElseThrow(() -> ApiException.notFound("Đơn không tồn tại")));
  }

  public OrderDetail cancel(Long user, Long id, String reason) {
    return workflow.cancel(user, id, reason, true);
  }

  static OrderSummary toSummary(OrderEntity o) {
    List<OrderItemEntity> items = o.getItems();
    OrderItemEntity first = items.isEmpty() ? null : items.get(0);
    int count = items.stream().mapToInt(OrderItemEntity::getQuantity).sum();
    return new OrderSummary(
        o.getId(),
        "NN" + String.format("%06d", o.getId()),
        o.getStatus(),
        count,
        first == null ? "" : first.getBookTitle(),
        first == null ? "" : first.getImageUrl(),
        o.getTotal(),
        o.getCreatedAt());
  }

  static OrderDetail toDetail(OrderEntity o) {
    List<LineItem> items =
        o.getItems().stream()
            .map(
                i ->
                    new LineItem(
                        i.getBookId(),
                        i.getBookTitle(),
                        i.getIsbn(),
                        i.getImageUrl(),
                        i.getUnitPrice(),
                        i.getQuantity(),
                        i.getLineTotal()))
            .toList();
    return new OrderDetail(
        o.getId(),
        "NN" + String.format("%06d", o.getId()),
        o.getStatus(),
        o.getRecipientName(),
        o.getRecipientPhone(),
        o.getShippingAddress(),
        o.getNote(),
        o.getPaymentMethod(),
        o.getPromotionCode(),
        o.getSubtotal(),
        o.getDiscount(),
        o.getShippingFee(),
        o.getTotal(),
        o.getCancelReason(),
        PENDING.equals(o.getStatus()),
        items,
        o.getCreatedAt(),
        o.getUpdatedAt());
  }
}
