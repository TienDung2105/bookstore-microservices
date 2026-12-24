package com.bookstore.api.feature.orderadmin;

import com.bookstore.api.common.ApiException;
import com.bookstore.api.common.InternalDtos.Account;
import com.bookstore.api.common.PageResponse;
import com.bookstore.api.domain.entity.OrderEntity;
import com.bookstore.api.domain.entity.OrderItemEntity;
import com.bookstore.api.feature.orderadmin.AdminOrderDtos.AdminOrderDetail;
import com.bookstore.api.feature.orderadmin.AdminOrderDtos.AdminOrderLine;
import com.bookstore.api.feature.orderadmin.AdminOrderDtos.AdminOrderSummary;
import com.bookstore.api.feature.orderadmin.AdminOrderDtos.StatusCounts;
import com.bookstore.api.internal.IdentityClient;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** UC15 Quản lý đơn hàng: tra cứu, xem chi tiết, chuyển trạng thái, hủy đơn và hoàn kho. */
@Service
public class AdminOrderService {

  @org.springframework.beans.factory.annotation.Autowired
  private org.springframework.transaction.PlatformTransactionManager transactionManager;

  private final AdminOrderRepository orders;
  private final com.bookstore.api.feature.order.OrderWorkflow workflow;

  private final IdentityClient identity;

  public AdminOrderService(
      AdminOrderRepository orders,
      com.bookstore.api.feature.order.OrderWorkflow workflow,
      IdentityClient identity) {
    this.identity = identity;
    this.orders = orders;
    this.workflow = workflow;
  }

  @Transactional(readOnly = true)
  public PageResponse<AdminOrderSummary> search(String status, String q, int page, int size) {
    String statusFilter = status == null || status.isBlank() ? null : status.trim().toUpperCase();
    if (statusFilter != null && !OrderTransitions.ALL.contains(statusFilter)) {
      throw ApiException.badRequest("Trạng thái không hợp lệ");
    }
    String keyword = q == null || q.isBlank() ? null : q.trim();
    Long orderId = parseOrderCode(keyword);
    var result =
        orders.search(
            statusFilter,
            orderId,
            orderId != null ? null : keyword,
            PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100)));
    return PageResponse.of(result, AdminOrderService::toSummary);
  }

  @Transactional(readOnly = true)
  public StatusCounts counts() {
    Map<String, Long> counts = new LinkedHashMap<>();
    OrderTransitions.ALL.forEach(s -> counts.put(s, 0L));
    long total = 0;
    for (Object[] row : orders.countByStatus()) {
      long n = ((Number) row[1]).longValue();
      counts.put((String) row[0], n);
      total += n;
    }
    return new StatusCounts(counts, total);
  }

  @Transactional(readOnly = true)
  public AdminOrderDetail get(Long id) {
    return toDetail(
        orders.findById(id).orElseThrow(() -> ApiException.notFound("Đơn hàng không tồn tại")));
  }

  public AdminOrderDetail updateStatus(Long id, String status, String reason) {
    if ("CANCELLED".equalsIgnoreCase(status)) workflow.cancel(null, id, reason, false);
    else workflow.change(id, status);
    return new org.springframework.transaction.support.TransactionTemplate(transactionManager)
        .execute(t -> get(id));
  }

  /** "NN000042", "nn42" hoặc "#42" → 42; chuỗi khác trả null để tìm theo tên/SĐT. */
  static Long parseOrderCode(String keyword) {
    if (keyword == null) {
      return null;
    }
    String s = keyword.toUpperCase();
    if (s.startsWith("NN") || s.startsWith("#")) {
      String digits = s.replaceFirst("^(NN|#)", "");
      if (digits.matches("\\d{1,12}")) {
        return Long.valueOf(digits);
      }
    }
    return null;
  }

  static String code(Long id) {
    return "NN" + String.format("%06d", id);
  }

  static AdminOrderSummary toSummary(OrderEntity o) {
    int count = o.getItems().stream().mapToInt(OrderItemEntity::getQuantity).sum();
    return new AdminOrderSummary(
        o.getId(),
        code(o.getId()),
        o.getStatus(),
        o.getRecipientName(),
        o.getRecipientPhone(),
        count,
        o.getTotal(),
        o.getCreatedAt());
  }

  private AdminOrderDetail toDetail(OrderEntity o) {
    var customer = identity.account(o.getUserId());
    String email = customer.map(Account::email).orElse(null);
    String name = customer.map(Account::fullName).orElse(null);
    List<AdminOrderLine> items =
        o.getItems().stream()
            .map(
                i ->
                    new AdminOrderLine(
                        i.getBookId(),
                        i.getBookTitle(),
                        i.getIsbn(),
                        i.getImageUrl(),
                        i.getUnitPrice(),
                        i.getQuantity(),
                        i.getLineTotal()))
            .toList();
    return new AdminOrderDetail(
        o.getId(),
        code(o.getId()),
        o.getStatus(),
        o.getUserId(),
        email,
        name,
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
        OrderTransitions.next(o.getStatus()),
        items,
        o.getCreatedAt(),
        o.getUpdatedAt());
  }
}
