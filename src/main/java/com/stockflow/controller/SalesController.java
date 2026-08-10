package com.stockflow.controller;

import com.stockflow.domain.enums.SalesOrderStatus;
import com.stockflow.dto.request.*;
import com.stockflow.dto.response.*;
import com.stockflow.service.SalesService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.*;

/** Exposes HTTP endpoints for sales operations. */
@RestController
@RequestMapping("/api/v1/sales")
@Tag(name = "Sales")
@SecurityRequirement(name = "bearerAuth")
public class SalesController {
  private final SalesService service;

  public SalesController(SalesService service) {
    this.service = service;
  }

  /** Returns a filtered, paginated order list. */
  @GetMapping("/orders")
  public Page<SalesOrderResponse> orders(
      @RequestParam(required = false) String q,
      @RequestParam(required = false) SalesOrderStatus status,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int size) {
    return service.orders(q, status, page, size);
  }

  /** Returns one order by identifier. */
  @GetMapping("/orders/{id}")
  public SalesOrderResponse order(@PathVariable Long id) {
    return service.order(id);
  }

  /** Creates order after validation. */
  @PostMapping("/orders")
  @ResponseStatus(HttpStatus.CREATED)
  @PreAuthorize("hasAnyRole('ADMIN','MANAGER','SALES_EMPLOYEE')")
  public SalesOrderResponse createOrder(
      @Valid @RequestBody SalesOrderRequest r, JwtAuthenticationToken auth) {
    return service.createOrder(r, actor(auth));
  }

  /** Updates order after validation. */
  @PutMapping("/orders/{id}")
  @PreAuthorize("hasAnyRole('ADMIN','MANAGER','SALES_EMPLOYEE')")
  public SalesOrderResponse updateOrder(
      @PathVariable Long id, @Valid @RequestBody SalesOrderRequest r) {
    return service.updateOrder(id, r);
  }

  /** Submits a draft order for further processing. */
  @PostMapping("/orders/{id}/submit")
  @PreAuthorize("hasAnyRole('ADMIN','MANAGER','SALES_EMPLOYEE')")
  public SalesOrderResponse submit(@PathVariable Long id) {
    return service.submit(id);
  }

  /** Completes a submitted sales order and deducts stock atomically. */
  @PostMapping("/orders/{id}/complete")
  @PreAuthorize("hasAnyRole('ADMIN','MANAGER','SALES_EMPLOYEE')")
  public SalesOrderResponse complete(@PathVariable Long id, JwtAuthenticationToken auth) {
    return service.complete(id, actor(auth));
  }

  @PostMapping("/orders/{id}/cancel")
  @PreAuthorize("hasAnyRole('ADMIN','MANAGER','SALES_EMPLOYEE')")
  public SalesOrderResponse cancel(@PathVariable Long id) { return service.cancel(id); }

  private Long actor(JwtAuthenticationToken auth) {
    return Long.parseLong(auth.getName());
  }
}
