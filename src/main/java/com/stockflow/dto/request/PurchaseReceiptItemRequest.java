package com.stockflow.dto.request;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

/** Carries validated input for purchase receipt item operations. */
public record PurchaseReceiptItemRequest(
    @NotNull Long itemId,
    @NotNull @DecimalMin(value = "0", inclusive = false) BigDecimal quantity) {}
