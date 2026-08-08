package com.stockflow.controller;

import com.stockflow.dto.request.*;
import com.stockflow.dto.response.*;
import com.stockflow.service.InventoryService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/inventory")
public class InventoryController {
    private final InventoryService service;

    public InventoryController(InventoryService service) {
        this.service = service;
    }

    @GetMapping("/products")
    public Page<ProductResponse> products(@RequestParam(required = false) String q, @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return service.products(q, page, size);
    }

    @GetMapping("/summary")
    public InventorySummaryResponse summary() {
        return service.summary();
    }

    @PostMapping("/products")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
    public ProductResponse create(@Valid @RequestBody ProductRequest r) {
        return service.create(r);
    }

    @PutMapping("/products/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
    public ProductResponse update(@PathVariable Long id, @Valid @RequestBody ProductRequest r) {
        return service.update(id, r);
    }

    @PostMapping("/movements")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER','WAREHOUSE_EMPLOYEE')")
    public StockMovementResponse move(@Valid @RequestBody StockMovementRequest r, JwtAuthenticationToken auth) {
        return service.move(r, Long.parseLong(auth.getName()));
    }

    @GetMapping("/categories")
    public List<LookupResponse> categories() {
        return service.categories();
    }

    @PostMapping("/categories")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
    public LookupResponse category(@Valid @RequestBody CategoryRequest r) {
        return service.createCategory(r);
    }

    @GetMapping("/warehouses")
    public List<LookupResponse> warehouses() {
        return service.warehouses();
    }

    @PostMapping("/warehouses")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
    public LookupResponse warehouse(@Valid @RequestBody WarehouseRequest r) {
        return service.createWarehouse(r);
    }
}
