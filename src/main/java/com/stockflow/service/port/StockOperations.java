package com.stockflow.service.port;

import com.stockflow.domain.enums.MovementType;
import com.stockflow.entity.Product;
import com.stockflow.entity.Warehouse;
import java.math.BigDecimal;
import java.util.List;

/** Defines the stock mutations available to application workflows. */
public interface StockOperations {

  /** Applies one validated stock adjustment and returns its resulting quantities. */
  StockAdjustment adjust(
      Product product,
      Warehouse warehouse,
      MovementType type,
      BigDecimal quantity,
      String reference,
      String notes,
      Long actor);

  /** Receives stock and records the corresponding inventory movement. */
  void receive(
      Product product,
      Warehouse warehouse,
      BigDecimal quantity,
      String reference,
      String notes,
      Long actor);

  /** Atomically validates and issues every requested product quantity. */
  void issueAll(
      List<StockRequest> requests, Warehouse warehouse, String reference, String notes, Long actor);

  /** Moves all requested quantities between warehouses as one atomic stock operation. */
  void transferAll(
      List<StockRequest> requests,
      Warehouse source,
      Warehouse destination,
      String reference,
      String notes,
      Long actor);

  /** Describes a requested product quantity for a batch stock issue. */
  record StockRequest(Product product, BigDecimal quantity) {}

  /** Describes the quantity change and resulting stock level. */
  record StockAdjustment(BigDecimal change, BigDecimal quantityAfter) {}
}
