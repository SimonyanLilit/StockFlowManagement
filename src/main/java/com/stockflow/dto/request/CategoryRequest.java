package com.stockflow.dto.request;

import jakarta.validation.constraints.*;


public record CategoryRequest(
    @NotBlank @Size(max = 120) String name, @Size(max = 500) String description) {}
