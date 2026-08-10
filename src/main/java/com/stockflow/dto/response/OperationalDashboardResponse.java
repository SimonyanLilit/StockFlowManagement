package com.stockflow.dto.response;

import java.math.BigDecimal;

public record OperationalDashboardResponse(long activeProducts, long warehouses, BigDecimal inventoryValue, BigDecimal todaySales, long lowStockItems) {}
