package com.stockflow.dto.request;

import jakarta.validation.constraints.*;

/** Carries validated input for customer operations. */
public record CustomerRequest(
    @NotBlank @Size(max = 180) String companyName,
    @Size(max = 180) String contactName,
    @Email @Size(max = 255) String email,
    @Size(max = 50) String phone,
    @Size(max = 500) String address,
    Boolean active) {}
