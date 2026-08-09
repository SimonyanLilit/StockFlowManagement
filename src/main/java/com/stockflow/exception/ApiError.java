package com.stockflow.exception;

import java.time.Instant;
import java.util.Map;

/** Represents the stable error response returned by the REST API. */
public record ApiError(
    Instant timestamp,
    int status,
    String error,
    String code,
    String message,
    String path,
    Map<String, String> validationErrors) {
  /** Creates an error response without field-validation details. */
  public static ApiError of(int status, String error, ErrorCode code, String message, String path) {
    return new ApiError(Instant.now(), status, error, code.name(), message, path, Map.of());
  }

  /** Creates a validation error response with field-specific messages. */
  public static ApiError validation(String message, String path, Map<String, String> errors) {
    return new ApiError(
        Instant.now(),
        400,
        "Bad Request",
        ErrorCode.VALIDATION_FAILED.name(),
        message,
        path,
        errors);
  }
}
