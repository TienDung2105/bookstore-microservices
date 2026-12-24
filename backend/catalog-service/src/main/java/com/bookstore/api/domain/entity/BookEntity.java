package com.bookstore.api.domain.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.Set;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "books")
@Getter
@Setter
@NoArgsConstructor
public class BookEntity {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(unique = true, length = 20)
  private String isbn;

  @Column(nullable = false, length = 250)
  private String title;

  @Column(nullable = false, length = 160)
  private String author = "";

  @Column(nullable = false, length = 160)
  private String publisher = "";

  @Column(name = "published_year")
  private Integer publishedYear;

  @Column(columnDefinition = "text", nullable = false)
  private String description = "";

  @Column(name = "image_url", length = 1000, nullable = false)
  private String imageUrl = "";

  @Column(nullable = false, precision = 12, scale = 2)
  private BigDecimal price;

  @Transient private int stock;

  @Column(name = "initial_stock", nullable = false)
  private int initialStock;

  @Column(name = "age_group", nullable = false, length = 60)
  private String ageGroup = "";

  @Column(nullable = false, length = 20)
  private String status = "DRAFT";

  @Column(name = "category_id")
  private Long categoryId;

  @Column(name = "list_price", precision = 12, scale = 2)
  private BigDecimal listPrice;

  @Column private Integer pages;

  @Column(nullable = false, length = 40)
  private String dimensions = "";

  @Transient private int lowStockThreshold = 5;

  @ManyToMany
  @jakarta.persistence.JoinTable(
      name = "book_collections",
      joinColumns = @jakarta.persistence.JoinColumn(name = "book_id"),
      inverseJoinColumns = @jakarta.persistence.JoinColumn(name = "collection_id"))
  private Set<CollectionEntity> collections = new LinkedHashSet<>();

  @Column(name = "created_at", nullable = false)
  private Instant createdAt = Instant.now();

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt = Instant.now();

  @PreUpdate
  public void updateTimestamp() {
    updatedAt = Instant.now();
  }
}
