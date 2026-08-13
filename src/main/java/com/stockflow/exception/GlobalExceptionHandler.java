package com.stockflow.exception;

import com.stockflow.service.MessageBundleService;
import jakarta.persistence.EntityNotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.context.i18n.LocaleContextHolder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Represents global exception handler error information. */
@RestControllerAdvice
public class GlobalExceptionHandler {
  private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);
  private final MessageBundleService messages;

  public GlobalExceptionHandler(MessageBundleService messages) {
    this.messages = messages;
  }

  @ExceptionHandler(AuthenticationException.class)
  ResponseEntity<ApiError> authentication(
      AuthenticationException exception, HttpServletRequest request) {
    log.warn("Authentication failed method={} path={}", request.getMethod(), request.getRequestURI());
    return response(
        HttpStatus.UNAUTHORIZED,
        ErrorCode.AUTHENTICATION_FAILED,
        localized("Invalid email or password"),
        request);
  }

  @ExceptionHandler(InvalidRefreshTokenException.class)
  ResponseEntity<ApiError> invalidRefreshToken(
      InvalidRefreshTokenException exception, HttpServletRequest request) {
    return response(
        HttpStatus.UNAUTHORIZED,
        ErrorCode.INVALID_REFRESH_TOKEN,
        localized(exception.getMessage()),
        request);
  }

  @ExceptionHandler(ConflictException.class)
  ResponseEntity<ApiError> conflict(ConflictException exception, HttpServletRequest request) {
    return response(
        HttpStatus.CONFLICT, exception.errorCode(), localized(exception.getMessage()), request);
  }

  @ExceptionHandler(ResourceNotFoundException.class)
  ResponseEntity<ApiError> resourceNotFound(
      ResourceNotFoundException exception, HttpServletRequest request) {
    return response(
        HttpStatus.NOT_FOUND, exception.errorCode(), localized(exception.getMessage()), request);
  }

  @ExceptionHandler(BusinessRuleException.class)
  ResponseEntity<ApiError> businessRule(
      BusinessRuleException exception, HttpServletRequest request) {
    return response(
        HttpStatus.BAD_REQUEST, exception.errorCode(), localized(exception.getMessage()), request);
  }

  @ExceptionHandler(EntityNotFoundException.class)
  ResponseEntity<ApiError> notFound(EntityNotFoundException exception, HttpServletRequest request) {
    return response(
        HttpStatus.NOT_FOUND,
        ErrorCode.RESOURCE_NOT_FOUND,
        localized(exception.getMessage()),
        request);
  }

  @ExceptionHandler(IllegalArgumentException.class)
  ResponseEntity<ApiError> invalidArgument(
      IllegalArgumentException exception, HttpServletRequest request) {
    return response(
        HttpStatus.BAD_REQUEST,
        ErrorCode.INVALID_REQUEST,
        localized(exception.getMessage()),
        request);
  }

  @ExceptionHandler(MethodArgumentNotValidException.class)
  ResponseEntity<ApiError> validation(
      MethodArgumentNotValidException exception, HttpServletRequest request) {
    Map<String, String> fields = new LinkedHashMap<>();
    for (FieldError error : exception.getBindingResult().getFieldErrors()) {
      fields.putIfAbsent(error.getField(), localized(error.getDefaultMessage()));
    }
    return ResponseEntity.badRequest()
        .body(
            ApiError.validation(
                localized("Request validation failed"), request.getRequestURI(), fields));
  }

  @ExceptionHandler(Exception.class)
  ResponseEntity<ApiError> unexpected(Exception exception, HttpServletRequest request) {
    log.error("Unhandled API exception method={} path={}", request.getMethod(), request.getRequestURI(), exception);
    return response(
        HttpStatus.INTERNAL_SERVER_ERROR,
        ErrorCode.INTERNAL_ERROR,
        localized("An unexpected error occurred"),
        request);
  }

  private ResponseEntity<ApiError> response(
      HttpStatus status, ErrorCode code, String message, HttpServletRequest request) {
    return ResponseEntity.status(status)
        .body(
            ApiError.of(
                status.value(), status.getReasonPhrase(), code, message, request.getRequestURI()));
  }

  private String localized(String message) {
    return messages.translate(message, LocaleContextHolder.getLocale());
  }
}
