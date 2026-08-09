package com.stockflow.dto.request;

import jakarta.validation.constraints.NotBlank;

/** Carries validated input for logout operations. */
public record LogoutRequest(@NotBlank String refreshToken) {}
