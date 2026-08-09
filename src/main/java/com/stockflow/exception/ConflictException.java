package com.stockflow.exception;

/** Indicates that a requested mutation conflicts with an existing resource. */
public class ConflictException extends IllegalArgumentException implements ErrorCoded {
  private final ErrorCode errorCode;

  public ConflictException(ErrorCode errorCode, String message) {
    super(message);
    this.errorCode = errorCode;
  }

  @Override
  public ErrorCode errorCode() {
    return errorCode;
  }
}
