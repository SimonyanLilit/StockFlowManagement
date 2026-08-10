package com.stockflow.dto.response;

import com.stockflow.entity.StockMovement;
import java.math.BigDecimal;
import java.time.Instant;

public record StockMovementDetailResponse(
    Long id, Long productId, String sku, String productName, Long warehouseId,
    String warehouseName, String type, BigDecimal quantityChange, BigDecimal quantityAfter,
    String reference, String notes, Long performedBy, Instant createdAt) {
  public static StockMovementDetailResponse from(StockMovement movement) {
    return new StockMovementDetailResponse(movement.getId(), movement.getProduct().getId(),
        movement.getProduct().getSku(), movement.getProduct().getName(), movement.getWarehouse().getId(),
        movement.getWarehouse().getName(), movement.getMovementType().name(), movement.getQuantityChange(),
        movement.getQuantityAfter(), movement.getReference(), movement.getNotes(), movement.getPerformedBy(),
        movement.getCreatedAt());
  }
}
