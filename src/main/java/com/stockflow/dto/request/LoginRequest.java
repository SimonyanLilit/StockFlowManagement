package com.stockflow.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Carries validated input for login operations. */
public record LoginRequest(
    @NotBlank @Email @Size(max = 255) String email, @NotBlank @Size(max = 128) String password) {}
