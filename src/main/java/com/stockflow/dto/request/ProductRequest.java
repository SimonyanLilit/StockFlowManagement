package com.stockflow.dto.request;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

/** Carries validated input for product operations. */
public record ProductRequest(
    @NotBlank @Size(max = 60) String sku,
    @NotBlank @Size(max = 180) String name,
    @Size(max = 1000) String description,
    Long categoryId,
    @NotBlank @Size(max = 30) String unit,
    @NotNull @DecimalMin("0") BigDecimal unitPrice,
    @NotNull @DecimalMin("0") @Digits(integer = 19, fraction = 0) BigDecimal reorderLevel,
    Boolean active) {}
