package com.stockflow.exception;

/** Indicates that a request violates an application or domain business rule. */
public class BusinessRuleException extends IllegalArgumentException implements ErrorCoded {
  private final ErrorCode errorCode;

  public BusinessRuleException(String message) {
    this(ErrorCode.BUSINESS_RULE_VIOLATION, message);
  }

  public BusinessRuleException(ErrorCode errorCode, String message) {
    super(message);
    this.errorCode = errorCode;
  }

  @Override
  public ErrorCode errorCode() {
    return errorCode;
  }
}
