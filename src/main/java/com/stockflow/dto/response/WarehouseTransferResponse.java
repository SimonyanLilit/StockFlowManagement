package com.stockflow.dto.response;

import com.stockflow.entity.WarehouseTransfer;
import java.time.Instant;
import java.util.List;

public record WarehouseTransferResponse(
    Long id, String transferNumber, Long sourceWarehouseId, String sourceWarehouse,
    Long destinationWarehouseId, String destinationWarehouse, String status, String notes,
    Long createdBy, Long approvedBy, Long completedBy, Instant createdAt, Instant completedAt,
    List<WarehouseTransferItemResponse> items) {
  public static WarehouseTransferResponse from(WarehouseTransfer transfer) {
    return new WarehouseTransferResponse(transfer.getId(), transfer.getTransferNumber(),
        transfer.getSourceWarehouse().getId(), transfer.getSourceWarehouse().getName(),
        transfer.getDestinationWarehouse().getId(), transfer.getDestinationWarehouse().getName(),
        transfer.getStatus().name(), transfer.getNotes(), transfer.getCreatedBy(), transfer.getApprovedBy(),
        transfer.getCompletedBy(), transfer.getCreatedAt(), transfer.getCompletedAt(),
        transfer.getItems().stream().map(WarehouseTransferItemResponse::from).toList());
  }
}
