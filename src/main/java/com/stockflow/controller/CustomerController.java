package com.stockflow.controller;

import com.stockflow.dto.request.CustomerRequest;
import com.stockflow.dto.response.CustomerResponse;
import com.stockflow.service.CustomerService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/** Exposes HTTP endpoints for customer operations. */
@RestController
@RequestMapping("/api/v1/sales/customers")
@Tag(name = "Customers")
@SecurityRequirement(name = "bearerAuth")
public class CustomerController {
  private final CustomerService service;

  public CustomerController(CustomerService service) {
    this.service = service;
  }

  /** Returns a filtered, paginated customer list. */
  @GetMapping
  public Page<CustomerResponse> customers(
      @RequestParam(required = false) String q,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int size) {
    return service.customers(q, page, size);
  }

  /** Returns active customers for order entry. */
  @GetMapping("/active")
  public List<CustomerResponse> activeCustomers() {
    return service.activeCustomers();
  }

  /** Creates customer after validation. */
  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  @PreAuthorize("hasAnyRole('ADMIN','MANAGER','SALES_EMPLOYEE')")
  public CustomerResponse createCustomer(@Valid @RequestBody CustomerRequest request) {
    return service.create(request);
  }

  /** Updates customer after validation. */
  @PutMapping("/{id}")
  @PreAuthorize("hasAnyRole('ADMIN','MANAGER','SALES_EMPLOYEE')")
  public CustomerResponse updateCustomer(
      @PathVariable Long id, @Valid @RequestBody CustomerRequest request) {
    return service.update(id, request);
  }
}
