package com.stockflow.controller;

import com.stockflow.dto.request.SupplierRequest;
import com.stockflow.dto.response.SupplierResponse;
import com.stockflow.service.SupplierService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/** Exposes HTTP endpoints for supplier operations. */
@RestController
@RequestMapping("/api/v1/purchasing/suppliers")
@Tag(name = "Suppliers")
@SecurityRequirement(name = "bearerAuth")
public class SupplierController {
  private final SupplierService service;

  public SupplierController(SupplierService service) {
    this.service = service;
  }

  /** Returns a filtered, paginated supplier list. */
  @GetMapping
  public Page<SupplierResponse> suppliers(
      @RequestParam(required = false) String q,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int size) {
    return service.suppliers(q, page, size);
  }

  /** Returns active suppliers for order entry. */
  @GetMapping("/active")
  public List<SupplierResponse> activeSuppliers() {
    return service.activeSuppliers();
  }

  /** Creates supplier after validation. */
  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
  public SupplierResponse createSupplier(@Valid @RequestBody SupplierRequest request) {
    return service.create(request);
  }

  /** Updates supplier after validation. */
  @PutMapping("/{id}")
  @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
  public SupplierResponse updateSupplier(
      @PathVariable Long id, @Valid @RequestBody SupplierRequest request) {
    return service.update(id, request);
  }
}
