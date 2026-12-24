package com.bookstore.api.domain.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "orders")
@Getter
@Setter
@NoArgsConstructor
public class OrderEntity {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "user_id", nullable = false)
  private Long userId;

  @Column(nullable = false, length = 20)
  private String status = "PENDING";

  @Column(name = "recipient_name", nullable = false, length = 120)
  private String recipientName;

  @Column(name = "recipient_phone", nullable = false, length = 30)
  private String recipientPhone;

  @Column(name = "shipping_address", nullable = false, length = 500)
  private String shippingAddress;

  @Column(name = "promotion_code", length = 40)
  private String promotionCode;

  @Column(nullable = false, precision = 12, scale = 2)
  private BigDecimal subtotal;

  @Column(nullable = false, precision = 12, scale = 2)
  private BigDecimal discount;

  @Column(nullable = false, precision = 12, scale = 2)
  private BigDecimal total;

  @Column(name = "shipping_fee", nullable = false, precision = 12, scale = 2)
  private BigDecimal shippingFee = BigDecimal.ZERO;

  @Column(name = "payment_method", nullable = false, length = 20)
  private String paymentMethod = "COD";

  @Column(nullable = false, length = 500)
  private String note = "";

  @Column(name = "cancel_reason", length = 255)
  private String cancelReason;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt = Instant.now();

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt = Instant.now();

  @OneToMany(
      mappedBy = "order",
      cascade = CascadeType.ALL,
      orphanRemoval = true,
      fetch = FetchType.LAZY)
  private List<OrderItemEntity> items = new ArrayList<>();

  public void addItem(OrderItemEntity item) {
    items.add(item);
    item.setOrder(this);
  }

  @PreUpdate
  public void updateTimestamp() {
    updatedAt = Instant.now();
  }
}
