package com.stockflow.exception;

/** Marks an application exception that exposes a stable API error code. */
public interface ErrorCoded {

  /** Returns the machine-readable error code associated with this failure. */
  ErrorCode errorCode();
}
