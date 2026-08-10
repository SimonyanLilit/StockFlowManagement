package com.stockflow.dto.response;

import java.math.BigDecimal;

public record MovementReportRow(String movementType, long movements, BigDecimal netQuantity) {}
