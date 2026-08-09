package com.stockflow.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Carries validated input for admin reset password operations. */
public record AdminResetPasswordRequest(@NotBlank @Size(min = 12, max = 128) String password) {}
