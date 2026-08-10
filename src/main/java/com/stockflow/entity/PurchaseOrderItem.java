package com.stockflow.entity;

import com.stockflow.exception.BusinessRuleException;
import jakarta.persistence.*;
import java.math.BigDecimal;
import org.hibernate.envers.Audited;

/** Represents the persisted purchase order item domain model. */
@Entity
@Table(name = "purchase_order_items")
@Audited
public class PurchaseOrderItem {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "purchase_order_id")
  private PurchaseOrder purchaseOrder;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "product_id")
  private Product product;

  @Column(nullable = false, precision = 19, scale = 0)
  private BigDecimal quantity;

  @Column(name = "received_quantity", nullable = false, precision = 19, scale = 0)
  private BigDecimal receivedQuantity = BigDecimal.ZERO;

  @Column(name = "unit_cost", nullable = false, precision = 19, scale = 2)
  private BigDecimal unitCost;

  @Column(name = "line_total", nullable = false, precision = 19, scale = 2)
  private BigDecimal lineTotal;

  protected PurchaseOrderItem() {}

  public PurchaseOrderItem(Product product, BigDecimal quantity, BigDecimal unitCost) {
    this.product = product;
    this.quantity = quantity;
    this.unitCost = unitCost;
    this.lineTotal = quantity.multiply(unitCost).setScale(2, java.math.RoundingMode.HALF_UP);
  }

  void attach(PurchaseOrder order) {
    purchaseOrder = order;
  }

  /** Adds a received quantity without allowing the ordered quantity to be exceeded. */
  public void receive(BigDecimal amount) {
    if (amount.signum() <= 0 || receivedQuantity.add(amount).compareTo(quantity) > 0)
      throw new BusinessRuleException("Received quantity exceeds the remaining order quantity");
    receivedQuantity = receivedQuantity.add(amount);
  }

  public boolean isFullyReceived() {
    return receivedQuantity.compareTo(quantity) == 0;
  }

  /** Performs the remaining operation. */
  public BigDecimal remaining() {
    return quantity.subtract(receivedQuantity);
  }

  public Long getId() {
    return id;
  }

  public Product getProduct() {
    return product;
  }

  public BigDecimal getQuantity() {
    return quantity;
  }

  public BigDecimal getReceivedQuantity() {
    return receivedQuantity;
  }

  public BigDecimal getUnitCost() {
    return unitCost;
  }

  public BigDecimal getLineTotal() {
    return lineTotal;
  }
}
