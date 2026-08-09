package com.stockflow.dto.response;

import com.stockflow.entity.SalesOrder;
import java.math.BigDecimal;
import java.time.*;
import java.util.List;

/** Represents sales order data returned by the API. */
public record SalesOrderResponse(
    Long id,
    String orderNumber,
    Long customerId,
    String customerName,
    Long warehouseId,
    String warehouseName,
    String status,
    LocalDate orderDate,
    BigDecimal totalAmount,
    String notes,
    Long createdBy,
    Long completedBy,
    Instant completedAt,
    Instant createdAt,
    Instant updatedAt,
    List<SalesOrderItemResponse> items) {
  /** Maps a sales order and its lines to an API representation. */
  public static SalesOrderResponse from(SalesOrder o) {
    return new SalesOrderResponse(
        o.getId(),
        o.getOrderNumber(),
        o.getCustomer().getId(),
        o.getCustomer().getCompanyName(),
        o.getWarehouse().getId(),
        o.getWarehouse().getName(),
        o.getStatus().name(),
        o.getOrderDate(),
        o.getTotalAmount(),
        o.getNotes(),
        o.getCreatedBy(),
        o.getCompletedBy(),
        o.getCompletedAt(),
        o.getCreatedAt(),
        o.getUpdatedAt(),
        o.getItems().stream().map(SalesOrderItemResponse::from).toList());
  }
}
