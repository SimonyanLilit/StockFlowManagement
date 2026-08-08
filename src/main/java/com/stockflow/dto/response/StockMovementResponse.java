package com.stockflow.dto.response; import java.math.BigDecimal;
public record StockMovementResponse(Long productId,Long warehouseId,BigDecimal quantityChange,BigDecimal quantityAfter){}
