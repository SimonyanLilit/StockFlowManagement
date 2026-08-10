package com.stockflow.entity;

import com.stockflow.domain.enums.WarehouseTransferStatus;
import com.stockflow.exception.BusinessRuleException;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.*;
import org.hibernate.envers.Audited;

/** Represents a stock transfer between two warehouses. */
@Entity
@Table(name = "warehouse_transfers")
@Audited
public class WarehouseTransfer {
  @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;

  @Column(name = "transfer_number", nullable = false, unique = true, length = 30)
  private String transferNumber;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "source_warehouse_id")
  private Warehouse sourceWarehouse;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "destination_warehouse_id")
  private Warehouse destinationWarehouse;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 30)
  private WarehouseTransferStatus status = WarehouseTransferStatus.DRAFT;

  @Column(length = 1000) private String notes;
  @Column(name = "created_by") private Long createdBy;
  @Column(name = "approved_by") private Long approvedBy;
  @Column(name = "completed_by") private Long completedBy;
  @Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;
  @Column(name = "updated_at", nullable = false) private Instant updatedAt;
  @Column(name = "completed_at") private Instant completedAt;

  @OneToMany(mappedBy = "transfer", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
  private List<WarehouseTransferItem> items = new ArrayList<>();

  protected WarehouseTransfer() {}

  public WarehouseTransfer(String number, Warehouse source, Warehouse destination, String notes, Long actor) {
    validateWarehouses(source, destination);
    transferNumber = number;
    sourceWarehouse = source;
    destinationWarehouse = destination;
    this.notes = notes;
    createdBy = actor;
  }

  public void updateDraft(Warehouse source, Warehouse destination, String notes) {
    requireStatus(WarehouseTransferStatus.DRAFT);
    validateWarehouses(source, destination);
    sourceWarehouse = source;
    destinationWarehouse = destination;
    this.notes = notes;
  }

  public void replaceItems(List<WarehouseTransferItem> values) {
    requireStatus(WarehouseTransferStatus.DRAFT);
    items.clear();
    values.forEach(item -> { item.attach(this); items.add(item); });
  }

  public void submit() { requireStatus(WarehouseTransferStatus.DRAFT); status = WarehouseTransferStatus.SUBMITTED; }
  public void approve(Long actor) { requireStatus(WarehouseTransferStatus.SUBMITTED); status = WarehouseTransferStatus.APPROVED; approvedBy = actor; }
  public void complete(Long actor) { requireStatus(WarehouseTransferStatus.APPROVED); status = WarehouseTransferStatus.COMPLETED; completedBy = actor; completedAt = Instant.now(); }
  public void cancel() {
    if (status == WarehouseTransferStatus.COMPLETED || status == WarehouseTransferStatus.CANCELLED)
      throw new BusinessRuleException("Warehouse transfer can no longer be cancelled");
    status = WarehouseTransferStatus.CANCELLED;
  }

  private void validateWarehouses(Warehouse source, Warehouse destination) {
    if (source.getId().equals(destination.getId())) throw new BusinessRuleException("Source and destination warehouses must be different");
  }
  private void requireStatus(WarehouseTransferStatus expected) {
    if (status != expected) throw new BusinessRuleException("Warehouse transfer must be " + expected.name().toLowerCase());
  }
  @PrePersist void create() { createdAt = updatedAt = Instant.now(); }
  @PreUpdate void touch() { updatedAt = Instant.now(); }

  public Long getId() { return id; }
  public String getTransferNumber() { return transferNumber; }
  public Warehouse getSourceWarehouse() { return sourceWarehouse; }
  public Warehouse getDestinationWarehouse() { return destinationWarehouse; }
  public WarehouseTransferStatus getStatus() { return status; }
  public String getNotes() { return notes; }
  public Long getCreatedBy() { return createdBy; }
  public Long getApprovedBy() { return approvedBy; }
  public Long getCompletedBy() { return completedBy; }
  public Instant getCreatedAt() { return createdAt; }
  public Instant getCompletedAt() { return completedAt; }
  public List<WarehouseTransferItem> getItems() { return items; }
}
