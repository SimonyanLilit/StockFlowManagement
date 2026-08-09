package com.stockflow.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Carries validated input for forgot password operations. */
public record ForgotPasswordRequest(@NotBlank @Email @Size(max = 255) String email) {}
