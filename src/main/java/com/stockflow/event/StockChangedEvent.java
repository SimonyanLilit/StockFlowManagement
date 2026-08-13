package com.stockflow.event;

import com.stockflow.domain.enums.MovementType;

import java.math.BigDecimal;

/**
 * Immutable application event emitted for each committed stock mutation.
 */
public record StockChangedEvent(
        Long productId,
        String productSku,
        Long warehouseId,
        String warehouseName,
        MovementType movementType,
        BigDecimal quantityChange,
        BigDecimal quantityAfter,
        BigDecimal reorderLevel) {
}
