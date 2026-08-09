package com.stockflow.dto.request;

import jakarta.validation.constraints.*;

/** Carries validated input for category operations. */
public record CategoryRequest(
    @NotBlank @Size(max = 120) String name, @Size(max = 500) String description) {}
