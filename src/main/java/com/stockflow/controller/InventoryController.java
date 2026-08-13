package com.stockflow.controller;

import com.stockflow.dto.request.*;
import com.stockflow.dto.response.*;
import com.stockflow.service.CategoryService;
import com.stockflow.service.InventoryService;
import com.stockflow.service.ProductService;
import com.stockflow.service.WarehouseService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

import java.util.List;

import com.stockflow.domain.enums.MovementType;
import org.springframework.data.domain.Page;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.*;

/**
 * Exposes HTTP endpoints for inventory operations.
 */
@RestController
@RequestMapping("/api/v1/inventory")
@Tag(name = "Inventory")
@SecurityRequirement(name = "bearerAuth")
public class InventoryController {
    private final ProductService products;
    private final InventoryService inventory;
    private final CategoryService categories;
    private final WarehouseService warehouses;

    public InventoryController(
            ProductService products,
            InventoryService inventory,
            CategoryService categories,
            WarehouseService warehouses) {
        this.products = products;
        this.inventory = inventory;
        this.categories = categories;
        this.warehouses = warehouses;
    }

    /**
     * Returns a filtered, paginated product list.
     *
     * @param q    optional text used to filter the results
     * @param page zero-based page index
     * @param size maximum number of records requested per page
     * @return result produced by the operation
     */
    @GetMapping("/products")
    public Page<ProductResponse> products(
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return products.products(q, page, size);
    }

    /**
     * Returns the current inventory summary metrics.
     *
     * @return result produced by the operation
     */
    @GetMapping("/summary")
    public InventorySummaryResponse summary() {
        return inventory.summary();
    }

    /**
     * Creates a new record after validation.
     *
     * @param r validated request payload
     * @return result produced by the operation
     */
    @PostMapping("/products")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
    public ProductResponse create(@Valid @RequestBody ProductRequest r) {
        return products.create(r);
    }

    /**
     * Updates the identified record after validation.
     *
     * @param id identifier of the requested record
     * @param r  validated request payload
     * @return result produced by the operation
     */
    @PutMapping("/products/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
    public ProductResponse update(@PathVariable Long id, @Valid @RequestBody ProductRequest r) {
        return products.update(id, r);
    }

    /**
     * Applies a validated stock movement and records its immutable history entry.
     *
     * @param r    validated request payload
     * @param auth authenticated JWT principal
     * @return result produced by the operation
     */
    @PostMapping("/movements")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER','WAREHOUSE_EMPLOYEE')")
    public StockMovementResponse move(
            @Valid @RequestBody StockMovementRequest r, JwtAuthenticationToken auth) {
        return inventory.move(r, Long.parseLong(auth.getName()));
    }

    @GetMapping("/movements")
    public Page<StockMovementDetailResponse> movements(@RequestParam(required = false) String q,
                                                       @RequestParam(required = false) Long productId, @RequestParam(required = false) Long warehouseId,
                                                       @RequestParam(required = false) MovementType type, @RequestParam(defaultValue = "0") int page,
                                                       @RequestParam(defaultValue = "20") int size) {
        return inventory.movements(q, productId, warehouseId, type, page, size);
    }

    /**
     * Returns the available product categories.
     *
     * @return result produced by the operation
     */
    @GetMapping("/categories")
    public List<LookupResponse> categories() {
        return categories.categories();
    }

    /**
     * Performs the category operation.
     *
     * @param r validated request payload
     * @return result produced by the operation
     */
    @PostMapping("/categories")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
    public LookupResponse category(@Valid @RequestBody CategoryRequest r) {
        return categories.create(r);
    }

    /**
     * Returns active warehouse lookup values.
     *
     * @return result produced by the operation
     */
    @GetMapping("/warehouses")
    public List<LookupResponse> warehouses() {
        return warehouses.warehouses();
    }

    @GetMapping("/warehouses/manage")
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
    public List<WarehouseResponse> managedWarehouses() {
        return warehouses.managedWarehouses();
    }

    /**
     * Performs the warehouse operation.
     *
     * @param r validated request payload
     * @return result produced by the operation
     */
    @PostMapping("/warehouses")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
    public LookupResponse warehouse(@Valid @RequestBody WarehouseRequest r) {
        return warehouses.create(r);
    }

    @PutMapping("/warehouses/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
    public WarehouseResponse warehouse(@PathVariable Long id, @Valid @RequestBody WarehouseUpdateRequest r) {
        return warehouses.update(id, r);
    }

    @PutMapping("/categories/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
    public LookupResponse category(@PathVariable Long id, @Valid @RequestBody CategoryRequest r) {
        return categories.update(id, r);
    }
}
