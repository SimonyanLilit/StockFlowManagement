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
     */
    @GetMapping("/products")
    public Page<ProductResponse> products(
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return products.products(q, page, size);
    }


    @GetMapping("/summary")
    public InventorySummaryResponse summary() {
        return inventory.summary();
    }


    @PostMapping("/products")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
    public ProductResponse create(@Valid @RequestBody ProductRequest r) {
        return products.create(r);
    }


    @PutMapping("/products/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
    public ProductResponse update(@PathVariable Long id, @Valid @RequestBody ProductRequest r) {
        return products.update(id, r);
    }

    /**
     * Applies a validated stock movement and records its immutable history entry.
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


    @GetMapping("/categories")
    public List<LookupResponse> categories() {
        return categories.categories();
    }


    @PostMapping("/categories")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
    public LookupResponse category(@Valid @RequestBody CategoryRequest r) {
        return categories.create(r);
    }

    /**
     * Returns active warehouse lookup values.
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
