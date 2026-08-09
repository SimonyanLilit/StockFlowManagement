package com.stockflow.exception;

import jakarta.persistence.EntityNotFoundException;

/** Indicates that an application resource could not be found. */
public class ResourceNotFoundException extends EntityNotFoundException implements ErrorCoded {
  private final ErrorCode errorCode;

  public ResourceNotFoundException(ErrorCode errorCode, String message) {
    super(message);
    this.errorCode = errorCode;
  }

  @Override
  public ErrorCode errorCode() {
    return errorCode;
  }
}
