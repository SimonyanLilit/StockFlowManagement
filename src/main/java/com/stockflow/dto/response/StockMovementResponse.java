package com.stockflow.dto.response;

import java.math.BigDecimal;

/** Represents stock movement data returned by the API. */
public record StockMovementResponse(
    Long productId, Long warehouseId, BigDecimal quantityChange, BigDecimal quantityAfter) {}
