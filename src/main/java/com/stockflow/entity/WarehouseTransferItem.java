package com.stockflow.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import org.hibernate.envers.Audited;

/** Represents one product quantity in a warehouse transfer. */
@Entity
@Table(name = "warehouse_transfer_items", uniqueConstraints = @UniqueConstraint(columnNames = {"warehouse_transfer_id", "product_id"}))
@Audited
public class WarehouseTransferItem {
  @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
  @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "warehouse_transfer_id") private WarehouseTransfer transfer;
  @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "product_id") private Product product;
  @Column(nullable = false, precision = 19, scale = 0) private BigDecimal quantity;

  protected WarehouseTransferItem() {}
  public WarehouseTransferItem(Product product, BigDecimal quantity) { this.product = product; this.quantity = quantity; }
  void attach(WarehouseTransfer value) { transfer = value; }
  public Long getId() { return id; }
  public Product getProduct() { return product; }
  public BigDecimal getQuantity() { return quantity; }
}
