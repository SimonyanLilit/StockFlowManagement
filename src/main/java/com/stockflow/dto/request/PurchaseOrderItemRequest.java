package com.stockflow.dto.request;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

/** Carries validated input for purchase order item operations. */
public record PurchaseOrderItemRequest(
    @NotNull Long productId,
    @NotNull @DecimalMin(value = "0", inclusive = false) BigDecimal quantity,
    @NotNull @DecimalMin("0") BigDecimal unitCost) {}
