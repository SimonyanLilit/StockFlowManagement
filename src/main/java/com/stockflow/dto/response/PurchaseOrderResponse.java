package com.stockflow.dto.response;

import com.stockflow.entity.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.List;

/** Represents purchase order data returned by the API. */
public record PurchaseOrderResponse(
    Long id,
    String orderNumber,
    Long supplierId,
    String supplierName,
    Long warehouseId,
    String warehouseName,
    String status,
    LocalDate orderDate,
    LocalDate expectedDate,
    BigDecimal totalAmount,
    String notes,
    Long createdBy,
    Long approvedBy,
    Instant approvedAt,
    Instant createdAt,
    Instant updatedAt,
    List<PurchaseOrderItemResponse> items) {
  /** Maps a purchase order and its lines to an API representation. */
  public static PurchaseOrderResponse from(PurchaseOrder po) {
    return new PurchaseOrderResponse(
        po.getId(),
        po.getOrderNumber(),
        po.getSupplier().getId(),
        po.getSupplier().getCompanyName(),
        po.getWarehouse().getId(),
        po.getWarehouse().getName(),
        po.getStatus().name(),
        po.getOrderDate(),
        po.getExpectedDate(),
        po.getTotalAmount(),
        po.getNotes(),
        po.getCreatedBy(),
        po.getApprovedBy(),
        po.getApprovedAt(),
        po.getCreatedAt(),
        po.getUpdatedAt(),
        po.getItems().stream().map(PurchaseOrderItemResponse::from).toList());
  }
}
