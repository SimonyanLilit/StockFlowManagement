package com.stockflow.dto.request;

import jakarta.validation.constraints.*;

/** Carries validated input for confirm password change operations. */
public record ConfirmPasswordChangeRequest(
    @NotBlank @Pattern(regexp = "\\d{6}", message = "must contain exactly 6 digits") String code,
    @NotBlank @Size(min = 12, max = 128) String newPassword) {}
