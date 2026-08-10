package com.stockflow.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.List;

public record WarehouseTransferRequest(
    @NotNull Long sourceWarehouseId,
    @NotNull Long destinationWarehouseId,
    @Size(max = 1000) String notes,
    @NotEmpty List<@Valid WarehouseTransferItemRequest> items) {}
