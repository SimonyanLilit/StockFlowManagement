package com.stockflow.exception;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.stockflow.service.MessageBundleService;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;

class GlobalExceptionHandlerTests {
  private final MessageBundleService messages = mock(MessageBundleService.class);
  private final HttpServletRequest request = mock(HttpServletRequest.class);
  private final GlobalExceptionHandler handler = new GlobalExceptionHandler(messages);

  @Test
  void conflictReturnsStableCodeAndHttp409() {
    when(request.getRequestURI()).thenReturn("/api/v1/sales/customers");
    when(messages.translate(eq("Customer already exists"), any()))
        .thenReturn("Customer already exists");

    var response =
        handler.conflict(
            new ConflictException(ErrorCode.CUSTOMER_ALREADY_EXISTS, "Customer already exists"),
            request);

    assertEquals(409, response.getStatusCode().value());
    assertEquals(ErrorCode.CUSTOMER_ALREADY_EXISTS.name(), response.getBody().code());
  }

  @Test
  void missingResourceReturnsSpecificCodeAndHttp404() {
    when(request.getRequestURI()).thenReturn("/api/v1/sales/orders/42");
    when(messages.translate(eq("Sales order not found"), any()))
        .thenReturn("Sales order not found");

    var response =
        handler.resourceNotFound(
            new ResourceNotFoundException(ErrorCode.SALES_ORDER_NOT_FOUND, "Sales order not found"),
            request);

    assertEquals(404, response.getStatusCode().value());
    assertEquals(ErrorCode.SALES_ORDER_NOT_FOUND.name(), response.getBody().code());
  }
}
