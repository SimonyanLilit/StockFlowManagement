package com.stockflow.dto.request;

import jakarta.validation.constraints.*;

public record WarehouseUpdateRequest(
    @NotBlank @Size(max = 30) String code,
    @NotBlank @Size(max = 120) String name,
    @Size(max = 255) String location,
    boolean active) {}
