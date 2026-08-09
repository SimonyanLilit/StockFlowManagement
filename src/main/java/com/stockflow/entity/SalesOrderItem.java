package com.stockflow.entity;

import jakarta.persistence.*;
import java.math.*;
import org.hibernate.envers.Audited;

/** Represents the persisted sales order item domain model. */
@Entity
@Table(name = "sales_order_items")
@Audited
public class SalesOrderItem {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "sales_order_id")
  private SalesOrder salesOrder;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "product_id")
  private Product product;

  @Column(nullable = false, precision = 19, scale = 3)
  private BigDecimal quantity;

  @Column(name = "unit_price", nullable = false, precision = 19, scale = 2)
  private BigDecimal unitPrice;

  @Column(name = "line_total", nullable = false, precision = 19, scale = 2)
  private BigDecimal lineTotal;

  protected SalesOrderItem() {}

  public SalesOrderItem(Product product, BigDecimal quantity, BigDecimal price) {
    this.product = product;
    this.quantity = quantity;
    unitPrice = price;
    lineTotal = quantity.multiply(price).setScale(2, RoundingMode.HALF_UP);
  }

  void attach(SalesOrder order) {
    salesOrder = order;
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

  public BigDecimal getUnitPrice() {
    return unitPrice;
  }

  public BigDecimal getLineTotal() {
    return lineTotal;
  }
}
