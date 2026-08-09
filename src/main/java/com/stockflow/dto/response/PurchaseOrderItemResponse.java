package com.stockflow.dto.response;

import com.stockflow.entity.PurchaseOrderItem;
import java.math.BigDecimal;

/** Represents purchase order item data returned by the API. */
public record PurchaseOrderItemResponse(
    Long id,
    Long productId,
    String sku,
    String productName,
    BigDecimal quantity,
    BigDecimal receivedQuantity,
    BigDecimal remainingQuantity,
    BigDecimal unitCost,
    BigDecimal lineTotal) {
  /** Maps a purchase-order line to its API representation. */
  public static PurchaseOrderItemResponse from(PurchaseOrderItem i) {
    return new PurchaseOrderItemResponse(
        i.getId(),
        i.getProduct().getId(),
        i.getProduct().getSku(),
        i.getProduct().getName(),
        i.getQuantity(),
        i.getReceivedQuantity(),
        i.remaining(),
        i.getUnitCost(),
        i.getLineTotal());
  }
}
