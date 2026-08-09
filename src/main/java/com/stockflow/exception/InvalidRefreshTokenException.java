package com.stockflow.exception;

/** Represents invalid refresh token exception error information. */
public class InvalidRefreshTokenException extends RuntimeException {
  public InvalidRefreshTokenException() {
    super("Refresh token is invalid, expired, or revoked");
  }
}
