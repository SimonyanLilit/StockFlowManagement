package com.stockflow.dto.response;

import java.math.BigDecimal;

public record InventoryReportRow(Long productId, String sku, String productName, Long warehouseId, String warehouse, BigDecimal quantity, BigDecimal unitPrice, BigDecimal value, boolean lowStock) {}
