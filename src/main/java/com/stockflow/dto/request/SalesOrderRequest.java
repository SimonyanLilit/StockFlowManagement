package com.stockflow.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.util.List;

/** Carries validated input for sales order operations. */
public record SalesOrderRequest(
    @NotNull Long customerId,
    @NotNull Long warehouseId,
    @NotNull LocalDate orderDate,
    @Size(max = 1000) String notes,
    @NotEmpty List<@Valid SalesOrderItemRequest> items) {}
