package com.stockflow.service;

import com.stockflow.dto.request.StockMovementRequest;
import com.stockflow.dto.response.InventorySummaryResponse;
import com.stockflow.dto.response.StockMovementResponse;
import com.stockflow.entity.Product;
import com.stockflow.entity.Warehouse;
import com.stockflow.exception.ErrorCode;
import com.stockflow.exception.ResourceNotFoundException;
import com.stockflow.repository.ProductRepository;
import com.stockflow.repository.WarehouseRepository;
import com.stockflow.service.port.StockOperations;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Coordinates inventory summaries and manually initiated stock movements. */
@Service
public class InventoryService {
  private final ProductRepository products;
  private final WarehouseRepository warehouses;
  private final StockOperations stock;

  public InventoryService(
      ProductRepository products, WarehouseRepository warehouses, StockOperations stock) {
    this.products = products;
    this.warehouses = warehouses;
    this.stock = stock;
  }

  /** Returns the current inventory summary metrics. */
  @Transactional(readOnly = true)
  public InventorySummaryResponse summary() {
    return new InventorySummaryResponse(
        products.count(), products.countLowStock(), warehouses.count());
  }

  /** Applies a validated stock movement and returns its resulting quantities. */
  @Transactional
  public StockMovementResponse move(StockMovementRequest r, Long actor) {
    Product p = requireProduct(r.productId());
    Warehouse w =
        warehouses
            .findById(r.warehouseId())
            .filter(Warehouse::isActive)
            .orElseThrow(
                () ->
                    new ResourceNotFoundException(
                        ErrorCode.WAREHOUSE_NOT_FOUND, "Warehouse not found"));
    StockOperations.StockAdjustment adjustment =
        stock.adjust(p, w, r.type(), r.quantity(), r.reference(), r.notes(), actor);
    return new StockMovementResponse(
        p.getId(), w.getId(), adjustment.change(), adjustment.quantityAfter());
  }

  private Product requireProduct(Long id) {
    return products
        .findById(id)
        .orElseThrow(
            () -> new ResourceNotFoundException(ErrorCode.PRODUCT_NOT_FOUND, "Product not found"));
  }
}
