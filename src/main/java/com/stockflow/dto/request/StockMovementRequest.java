package com.stockflow.dto.request;

import com.stockflow.domain.enums.MovementType;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;

/** Carries validated input for stock movement operations. */
public record StockMovementRequest(
    @NotNull Long productId,
    @NotNull Long warehouseId,
    @NotNull MovementType type,
    @NotNull @Digits(integer = 19, fraction = 0) BigDecimal quantity,
    @Size(max = 120) String reference,
    @Size(max = 500) String notes) {}
