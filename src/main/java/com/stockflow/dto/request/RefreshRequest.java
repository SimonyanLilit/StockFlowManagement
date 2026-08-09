package com.stockflow.dto.request;

import jakarta.validation.constraints.NotBlank;

/** Carries validated input for refresh operations. */
public record RefreshRequest(@NotBlank String refreshToken) {}
