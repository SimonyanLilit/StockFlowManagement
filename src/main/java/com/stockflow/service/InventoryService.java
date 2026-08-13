package com.stockflow.service;

import com.stockflow.dto.request.StockMovementRequest;
import com.stockflow.dto.response.InventorySummaryResponse;
import com.stockflow.dto.response.StockMovementResponse;
import com.stockflow.dto.response.StockMovementDetailResponse;
import com.stockflow.domain.enums.MovementType;
import com.stockflow.entity.Product;
import com.stockflow.entity.Warehouse;
import com.stockflow.exception.ErrorCode;
import com.stockflow.exception.ResourceNotFoundException;
import com.stockflow.repository.ProductRepository;
import com.stockflow.repository.WarehouseRepository;
import com.stockflow.repository.StockMovementRepository;
import org.springframework.data.domain.*;
import com.stockflow.service.port.StockOperations;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Coordinates inventory summaries and manually initiated stock movements.
 */
@Service
public class InventoryService {
    private final ProductRepository products;
    private final WarehouseRepository warehouses;
    private final StockOperations stock;
    private final StockMovementRepository movements;

    public InventoryService(
            ProductRepository products, WarehouseRepository warehouses, StockOperations stock, StockMovementRepository movements) {
        this.products = products;
        this.warehouses = warehouses;
        this.stock = stock;
        this.movements = movements;
    }

    @Transactional(readOnly = true)
    public Page<StockMovementDetailResponse> movements(String q, Long productId, Long warehouseId,
                                                       MovementType type, int page, int size) {
        Pageable pageable = PageRequest.of(Math.max(0, page), Math.min(Math.max(size, 1), 100), Sort.by(Sort.Direction.DESC, "createdAt", "id"));
        return movements.search(q == null ? "" : q.trim(), productId, warehouseId, type, pageable).map(StockMovementDetailResponse::from);
    }

    /**
     * Returns the current inventory summary metrics.
     *
     * @return result produced by the operation
     */
    @Transactional(readOnly = true)
    public InventorySummaryResponse summary() {
        return new InventorySummaryResponse(
                products.count(), products.countLowStock(), warehouses.count());
    }

    /**
     * Applies a validated stock movement and returns its resulting quantities.
     *
     * @param r     validated request payload
     * @param actor identifier of the user performing the operation
     * @return result produced by the operation
     */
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
