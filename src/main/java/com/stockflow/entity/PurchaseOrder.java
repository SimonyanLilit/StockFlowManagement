package com.stockflow.entity;

import com.stockflow.domain.enums.PurchaseOrderStatus;
import com.stockflow.exception.BusinessRuleException;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import org.hibernate.envers.Audited;

/** Represents the persisted purchase order domain model. */
@Entity
@Table(name = "purchase_orders")
@Audited
public class PurchaseOrder {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "order_number", nullable = false, unique = true, length = 30)
  private String orderNumber;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "supplier_id")
  private Supplier supplier;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "warehouse_id")
  private Warehouse warehouse;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 30)
  private PurchaseOrderStatus status = PurchaseOrderStatus.DRAFT;

  @Column(name = "order_date", nullable = false)
  private LocalDate orderDate;

  @Column(name = "expected_date")
  private LocalDate expectedDate;

  @Column(name = "total_amount", nullable = false, precision = 19, scale = 2)
  private BigDecimal totalAmount = BigDecimal.ZERO;

  @Column(length = 1000)
  private String notes;

  @Column(name = "created_by")
  private Long createdBy;

  @Column(name = "approved_by")
  private Long approvedBy;

  @Column(name = "approved_at")
  private Instant approvedAt;

  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;

  @OneToMany(
      mappedBy = "purchaseOrder",
      cascade = CascadeType.ALL,
      orphanRemoval = true,
      fetch = FetchType.EAGER)
  private List<PurchaseOrderItem> items = new ArrayList<>();

  protected PurchaseOrder() {}

  public PurchaseOrder(
      String number,
      Supplier supplier,
      Warehouse warehouse,
      LocalDate orderDate,
      LocalDate expectedDate,
      String notes,
      Long actor) {
    this.orderNumber = number;
    this.supplier = supplier;
    this.warehouse = warehouse;
    this.orderDate = orderDate;
    this.expectedDate = expectedDate;
    this.notes = notes;
    this.createdBy = actor;
  }

  /** Replaces the draft order lines and recalculates the order total. */
  public void replaceItems(List<PurchaseOrderItem> values) {
    requireDraft();
    items.clear();
    values.forEach(
        item -> {
          item.attach(this);
          items.add(item);
        });
    totalAmount =
        items.stream()
            .map(PurchaseOrderItem::getLineTotal)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
  }

  /** Updates draft after validation. */
  public void updateDraft(
      Supplier supplier,
      Warehouse warehouse,
      LocalDate orderDate,
      LocalDate expectedDate,
      String notes) {
    requireDraft();
    this.supplier = supplier;
    this.warehouse = warehouse;
    this.orderDate = orderDate;
    this.expectedDate = expectedDate;
    this.notes = notes;
  }

  /** Submits a draft order for further processing. */
  public void submit() {
    requireStatus(PurchaseOrderStatus.DRAFT);
    status = PurchaseOrderStatus.SUBMITTED;
  }

  /** Approves a submitted purchase order. */
  public void approve(Long actor) {
    requireStatus(PurchaseOrderStatus.SUBMITTED);
    status = PurchaseOrderStatus.APPROVED;
    approvedBy = actor;
    approvedAt = Instant.now();
  }

  public void cancel() {
    if (status == PurchaseOrderStatus.RECEIVED || status == PurchaseOrderStatus.PARTIALLY_RECEIVED || status == PurchaseOrderStatus.CANCELLED)
      throw new BusinessRuleException("Purchase order can no longer be cancelled");
    status = PurchaseOrderStatus.CANCELLED;
  }

  /** Updates receipt status after validation. */
  public void updateReceiptStatus() {
    status =
        items.stream().allMatch(PurchaseOrderItem::isFullyReceived)
            ? PurchaseOrderStatus.RECEIVED
            : PurchaseOrderStatus.PARTIALLY_RECEIVED;
  }

  /** Performs the can receive operation. */
  public boolean canReceive() {
    return status == PurchaseOrderStatus.APPROVED
        || status == PurchaseOrderStatus.PARTIALLY_RECEIVED;
  }

  private void requireDraft() {
    requireStatus(PurchaseOrderStatus.DRAFT);
  }

  private void requireStatus(PurchaseOrderStatus expected) {
    if (status != expected)
      throw new BusinessRuleException("Purchase order must be " + expected.name().toLowerCase());
  }

  @PrePersist
  void create() {
    createdAt = updatedAt = Instant.now();
  }

  @PreUpdate
  void updateTime() {
    updatedAt = Instant.now();
  }

  public Long getId() {
    return id;
  }

  public String getOrderNumber() {
    return orderNumber;
  }

  public Supplier getSupplier() {
    return supplier;
  }

  public Warehouse getWarehouse() {
    return warehouse;
  }

  public PurchaseOrderStatus getStatus() {
    return status;
  }

  public LocalDate getOrderDate() {
    return orderDate;
  }

  public LocalDate getExpectedDate() {
    return expectedDate;
  }

  public BigDecimal getTotalAmount() {
    return totalAmount;
  }

  public String getNotes() {
    return notes;
  }

  public Long getCreatedBy() {
    return createdBy;
  }

  public Long getApprovedBy() {
    return approvedBy;
  }

  public Instant getApprovedAt() {
    return approvedAt;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }

  public Instant getUpdatedAt() {
    return updatedAt;
  }

  public List<PurchaseOrderItem> getItems() {
    return items;
  }
}
