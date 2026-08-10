package com.stockflow.dto.request;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record WarehouseTransferItemRequest(
    @NotNull Long productId,
    @NotNull @DecimalMin("1") @Digits(integer = 19, fraction = 0) BigDecimal quantity) {}
