package com.stockflow.dto.request;

import jakarta.validation.constraints.*;

/** Carries validated input for warehouse operations. */
public record WarehouseRequest(
    @NotBlank @Size(max = 30) String code,
    @NotBlank @Size(max = 120) String name,
    @Size(max = 255) String location) {}
