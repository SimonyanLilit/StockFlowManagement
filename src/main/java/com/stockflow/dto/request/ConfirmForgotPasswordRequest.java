package com.stockflow.dto.request;

import jakarta.validation.constraints.*;

/** Carries validated input for confirm forgot password operations. */
public record ConfirmForgotPasswordRequest(
    @NotBlank @Email @Size(max = 255) String email,
    @NotBlank @Pattern(regexp = "\\d{6}", message = "must contain exactly 6 digits") String code,
    @NotBlank @Size(min = 12, max = 128) String newPassword) {}
