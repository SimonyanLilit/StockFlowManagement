package com.stockflow.dto.response;

/** Represents auth data returned by the API. */
public record AuthResponse(
    String accessToken, String refreshToken, String tokenType, long expiresIn, UserResponse user) {}
