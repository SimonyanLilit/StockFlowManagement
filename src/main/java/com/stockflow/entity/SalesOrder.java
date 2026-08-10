package com.stockflow.entity;

import com.stockflow.domain.enums.SalesOrderStatus;
import com.stockflow.exception.BusinessRuleException;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import org.hibernate.envers.Audited;

/** Represents the persisted sales order domain model. */
@Entity
@Table(name = "sales_orders")
@Audited
public class SalesOrder {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "order_number", nullable = false, unique = true, length = 30)
  private String orderNumber;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "customer_id")
  private Customer customer;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "warehouse_id")
  private Warehouse warehouse;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 30)
  private SalesOrderStatus status = SalesOrderStatus.DRAFT;

  @Column(name = "order_date", nullable = false)
  private LocalDate orderDate;

  @Column(name = "total_amount", nullable = false, precision = 19, scale = 2)
  private BigDecimal totalAmount = BigDecimal.ZERO;

  @Column(length = 1000)
  private String notes;

  @Column(name = "created_by")
  private Long createdBy;

  @Column(name = "completed_by")
  private Long completedBy;

  @Column(name = "completed_at")
  private Instant completedAt;

  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;

  @OneToMany(
      mappedBy = "salesOrder",
      cascade = CascadeType.ALL,
      orphanRemoval = true,
      fetch = FetchType.EAGER)
  private List<SalesOrderItem> items = new ArrayList<>();

  protected SalesOrder() {}

  public SalesOrder(
      String number,
      Customer customer,
      Warehouse warehouse,
      LocalDate date,
      String notes,
      Long actor) {
    orderNumber = number;
    this.customer = customer;
    this.warehouse = warehouse;
    orderDate = date;
    this.notes = notes;
    createdBy = actor;
  }

  /** Replaces the draft order lines and recalculates the order total. */
  public void replaceItems(List<SalesOrderItem> values) {
    requireStatus(SalesOrderStatus.DRAFT);
    items.clear();
    values.forEach(
        i -> {
          i.attach(this);
          items.add(i);
        });
    totalAmount =
        items.stream().map(SalesOrderItem::getLineTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
  }

  /** Updates draft after validation. */
  public void updateDraft(Customer customer, Warehouse warehouse, LocalDate date, String notes) {
    requireStatus(SalesOrderStatus.DRAFT);
    this.customer = customer;
    this.warehouse = warehouse;
    orderDate = date;
    this.notes = notes;
  }

  /** Submits a draft order for further processing. */
  public void submit() {
    requireStatus(SalesOrderStatus.DRAFT);
    status = SalesOrderStatus.SUBMITTED;
  }

  /** Marks the submitted order complete and records the responsible actor and time. */
  public void complete(Long actor) {
    requireStatus(SalesOrderStatus.SUBMITTED);
    status = SalesOrderStatus.COMPLETED;
    completedBy = actor;
    completedAt = Instant.now();
  }

  public void cancel() {
    if (status == SalesOrderStatus.COMPLETED || status == SalesOrderStatus.CANCELLED)
      throw new BusinessRuleException("Sales order can no longer be cancelled");
    status = SalesOrderStatus.CANCELLED;
  }

  private void requireStatus(SalesOrderStatus expected) {
    if (status != expected)
      throw new BusinessRuleException("Sales order must be " + expected.name().toLowerCase());
  }

  @PrePersist
  void create() {
    createdAt = updatedAt = Instant.now();
  }

  @PreUpdate
  void touch() {
    updatedAt = Instant.now();
  }

  public Long getId() {
    return id;
  }

  public String getOrderNumber() {
    return orderNumber;
  }

  public Customer getCustomer() {
    return customer;
  }

  public Warehouse getWarehouse() {
    return warehouse;
  }

  public SalesOrderStatus getStatus() {
    return status;
  }

  public LocalDate getOrderDate() {
    return orderDate;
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

  public Long getCompletedBy() {
    return completedBy;
  }

  public Instant getCompletedAt() {
    return completedAt;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }

  public Instant getUpdatedAt() {
    return updatedAt;
  }

  public List<SalesOrderItem> getItems() {
    return items;
  }
}
