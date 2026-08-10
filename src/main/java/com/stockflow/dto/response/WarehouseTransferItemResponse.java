package com.stockflow.dto.response;

import com.stockflow.entity.WarehouseTransferItem;
import java.math.BigDecimal;

public record WarehouseTransferItemResponse(Long id, Long productId, String sku, String productName, BigDecimal quantity) {
  public static WarehouseTransferItemResponse from(WarehouseTransferItem item) {
    return new WarehouseTransferItemResponse(item.getId(), item.getProduct().getId(), item.getProduct().getSku(), item.getProduct().getName(), item.getQuantity());
  }
}
