package com.stockflow.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import org.hibernate.envers.Audited;

/** Represents the persisted product domain model. */
@Entity
@Table(name = "products")
@Audited
public class Product {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false, unique = true, length = 60)
  private String sku;

  @Column(nullable = false, length = 180)
  private String name;

  @Column(length = 1000)
  private String description;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "category_id")
  private Category category;

  @Column(nullable = false, length = 30)
  private String unit;

  @Column(name = "unit_price", nullable = false, precision = 19, scale = 2)
  private BigDecimal unitPrice;

  @Column(name = "reorder_level", nullable = false, precision = 19, scale = 3)
  private BigDecimal reorderLevel;

  @Column(nullable = false)
  private boolean active = true;

  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;

  protected Product() {}

  public Product(
      String sku,
      String name,
      String description,
      Category category,
      String unit,
      BigDecimal unitPrice,
      BigDecimal reorderLevel) {
    update(sku, name, description, category, unit, unitPrice, reorderLevel, true);
  }

  @PrePersist
  void create() {
    createdAt = updatedAt = Instant.now();
  }

  @PreUpdate
  void updateTime() {
    updatedAt = Instant.now();
  }

  /** Updates the identified record after validation. */
  public void update(
      String sku,
      String name,
      String description,
      Category category,
      String unit,
      BigDecimal price,
      BigDecimal reorder,
      boolean active) {
    this.sku = sku;
    this.name = name;
    this.description = description;
    this.category = category;
    this.unit = unit;
    this.unitPrice = price;
    this.reorderLevel = reorder;
    this.active = active;
  }

  public Long getId() {
    return id;
  }

  public String getSku() {
    return sku;
  }

  public String getName() {
    return name;
  }

  public String getDescription() {
    return description;
  }

  public Category getCategory() {
    return category;
  }

  public String getUnit() {
    return unit;
  }

  public BigDecimal getUnitPrice() {
    return unitPrice;
  }

  public BigDecimal getReorderLevel() {
    return reorderLevel;
  }

  public boolean isActive() {
    return active;
  }

  public Instant getUpdatedAt() {
    return updatedAt;
  }
}
