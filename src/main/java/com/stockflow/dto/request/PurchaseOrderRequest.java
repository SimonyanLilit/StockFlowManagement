package com.stockflow.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.util.List;

/** Carries validated input for purchase order operations. */
public record PurchaseOrderRequest(
    @NotNull Long supplierId,
    @NotNull Long warehouseId,
    @NotNull LocalDate orderDate,
    LocalDate expectedDate,
    @Size(max = 1000) String notes,
    @NotEmpty List<@Valid PurchaseOrderItemRequest> items) {}
