package com.stockflow.dto.response;

import java.time.Instant;
import java.util.List;

/** Represents user revision data returned by the API. */
public record UserRevisionResponse(
    Number revision,
    Instant changedAt,
    String operation,
    Long userId,
    String firstName,
    String lastName,
    String email,
    boolean enabled,
    List<String> roles) {}
