package com.stockflow.entity;

import com.stockflow.domain.enums.MovementType;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import org.hibernate.envers.Audited;

/** Represents the persisted stock movement domain model. */
@Entity
@Table(name = "stock_movements")
@Audited
public class StockMovement {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "product_id")
  private Product product;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "warehouse_id")
  private Warehouse warehouse;

  @Enumerated(EnumType.STRING)
  @Column(name = "movement_type", nullable = false, length = 20)
  private MovementType movementType;

  @Column(name = "quantity_change", nullable = false, precision = 19, scale = 0)
  private BigDecimal quantityChange;

  @Column(name = "quantity_after", nullable = false, precision = 19, scale = 0)
  private BigDecimal quantityAfter;

  @Column(length = 120)
  private String reference;

  @Column(length = 500)
  private String notes;

  @Column(name = "performed_by")
  private Long performedBy;

  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;

  protected StockMovement() {}

  public StockMovement(
      Product p,
      Warehouse w,
      MovementType type,
      BigDecimal change,
      BigDecimal after,
      String reference,
      String notes,
      Long actor) {
    product = p;
    warehouse = w;
    movementType = type;
    quantityChange = change;
    quantityAfter = after;
    this.reference = reference;
    this.notes = notes;
    performedBy = actor;
  }

  @PrePersist
  void create() {
    createdAt = Instant.now();
  }

  public Long getId() { return id; }
  public Product getProduct() { return product; }
  public Warehouse getWarehouse() { return warehouse; }
  public MovementType getMovementType() { return movementType; }
  public BigDecimal getQuantityChange() { return quantityChange; }
  public BigDecimal getQuantityAfter() { return quantityAfter; }
  public String getReference() { return reference; }
  public String getNotes() { return notes; }
  public Long getPerformedBy() { return performedBy; }
  public Instant getCreatedAt() { return createdAt; }
}
