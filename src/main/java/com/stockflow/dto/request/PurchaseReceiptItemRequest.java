package com.stockflow.dto.request;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

/** Carries validated input for purchase receipt item operations. */
public record PurchaseReceiptItemRequest(
    @NotNull Long itemId,
    @NotNull @DecimalMin("1") @Digits(integer = 19, fraction = 0) BigDecimal quantity) {}
