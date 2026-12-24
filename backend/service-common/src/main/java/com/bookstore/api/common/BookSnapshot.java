package com.bookstore.api.common;

import java.math.BigDecimal;
import java.time.Instant;

public class BookSnapshot {
  private Long id;

  public Long getId() {
    return id;
  }

  public void setId(Long value) {
    id = value;
  }

  private String isbn;

  public String getIsbn() {
    return isbn;
  }

  public void setIsbn(String value) {
    isbn = value;
  }

  private String title;

  public String getTitle() {
    return title;
  }

  public void setTitle(String value) {
    title = value;
  }

  private String author = "";

  public String getAuthor() {
    return author;
  }

  public void setAuthor(String value) {
    author = value;
  }

  private String publisher = "";

  public String getPublisher() {
    return publisher;
  }

  public void setPublisher(String value) {
    publisher = value;
  }

  private Integer publishedYear;

  public Integer getPublishedYear() {
    return publishedYear;
  }

  public void setPublishedYear(Integer value) {
    publishedYear = value;
  }

  private String description = "";

  public String getDescription() {
    return description;
  }

  public void setDescription(String value) {
    description = value;
  }

  private String imageUrl = "";

  public String getImageUrl() {
    return imageUrl;
  }

  public void setImageUrl(String value) {
    imageUrl = value;
  }

  private BigDecimal price;

  public BigDecimal getPrice() {
    return price;
  }

  public void setPrice(BigDecimal value) {
    price = value;
  }

  private int stock;

  public int getStock() {
    return stock;
  }

  public void setStock(int value) {
    stock = value;
  }

  private String ageGroup = "";

  public String getAgeGroup() {
    return ageGroup;
  }

  public void setAgeGroup(String value) {
    ageGroup = value;
  }

  private String status = "DRAFT";

  public String getStatus() {
    return status;
  }

  public void setStatus(String value) {
    status = value;
  }

  private Long categoryId;

  public Long getCategoryId() {
    return categoryId;
  }

  public void setCategoryId(Long value) {
    categoryId = value;
  }

  private BigDecimal listPrice;

  public BigDecimal getListPrice() {
    return listPrice;
  }

  public void setListPrice(BigDecimal value) {
    listPrice = value;
  }

  private Integer pages;

  public Integer getPages() {
    return pages;
  }

  public void setPages(Integer value) {
    pages = value;
  }

  private String dimensions = "";

  public String getDimensions() {
    return dimensions;
  }

  public void setDimensions(String value) {
    dimensions = value;
  }

  private int lowStockThreshold = 5;

  public int getLowStockThreshold() {
    return lowStockThreshold;
  }

  public void setLowStockThreshold(int value) {
    lowStockThreshold = value;
  }

  private Instant createdAt = Instant.now();

  public Instant getCreatedAt() {
    return createdAt;
  }

  public void setCreatedAt(Instant value) {
    createdAt = value;
  }

  private Instant updatedAt = Instant.now();

  public Instant getUpdatedAt() {
    return updatedAt;
  }

  public void setUpdatedAt(Instant value) {
    updatedAt = value;
  }
}
