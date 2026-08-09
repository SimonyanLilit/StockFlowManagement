package com.stockflow.dto.response;

import com.stockflow.entity.SalesOrderItem;
import java.math.BigDecimal;

/** Represents sales order item data returned by the API. */
public record SalesOrderItemResponse(
    Long id,
    Long productId,
    String sku,
    String productName,
    BigDecimal quantity,
    BigDecimal unitPrice,
    BigDecimal lineTotal) {
  /** Maps a sales-order line to its API representation. */
  public static SalesOrderItemResponse from(SalesOrderItem i) {
    return new SalesOrderItemResponse(
        i.getId(),
        i.getProduct().getId(),
        i.getProduct().getSku(),
        i.getProduct().getName(),
        i.getQuantity(),
        i.getUnitPrice(),
        i.getLineTotal());
  }
}
