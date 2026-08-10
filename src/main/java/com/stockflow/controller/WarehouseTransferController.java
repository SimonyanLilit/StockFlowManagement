package com.stockflow.controller;

import com.stockflow.domain.enums.WarehouseTransferStatus;
import com.stockflow.dto.request.WarehouseTransferRequest;
import com.stockflow.dto.response.WarehouseTransferResponse;
import com.stockflow.service.WarehouseTransferService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/transfers")
@Tag(name = "Warehouse transfers")
@SecurityRequirement(name = "bearerAuth")
public class WarehouseTransferController {
  private final WarehouseTransferService service;
  public WarehouseTransferController(WarehouseTransferService service) { this.service = service; }
  @GetMapping public Page<WarehouseTransferResponse> transfers(@RequestParam(required=false) String q, @RequestParam(required=false) WarehouseTransferStatus status, @RequestParam(defaultValue="0") int page, @RequestParam(defaultValue="20") int size) { return service.transfers(q,status,page,size); }
  @GetMapping("/{id}") public WarehouseTransferResponse transfer(@PathVariable Long id) { return service.transfer(id); }
  @PostMapping @ResponseStatus(HttpStatus.CREATED) @PreAuthorize("hasAnyRole('ADMIN','MANAGER')") public WarehouseTransferResponse create(@Valid @RequestBody WarehouseTransferRequest r, JwtAuthenticationToken auth) { return service.create(r,actor(auth)); }
  @PutMapping("/{id}") @PreAuthorize("hasAnyRole('ADMIN','MANAGER')") public WarehouseTransferResponse update(@PathVariable Long id,@Valid @RequestBody WarehouseTransferRequest r) { return service.update(id,r); }
  @PostMapping("/{id}/submit") @PreAuthorize("hasAnyRole('ADMIN','MANAGER')") public WarehouseTransferResponse submit(@PathVariable Long id) { return service.submit(id); }
  @PostMapping("/{id}/approve") @PreAuthorize("hasAnyRole('ADMIN','MANAGER')") public WarehouseTransferResponse approve(@PathVariable Long id,JwtAuthenticationToken auth) { return service.approve(id,actor(auth)); }
  @PostMapping("/{id}/complete") @PreAuthorize("hasAnyRole('ADMIN','MANAGER','WAREHOUSE_EMPLOYEE')") public WarehouseTransferResponse complete(@PathVariable Long id,JwtAuthenticationToken auth) { return service.complete(id,actor(auth)); }
  @PostMapping("/{id}/cancel") @PreAuthorize("hasAnyRole('ADMIN','MANAGER')") public WarehouseTransferResponse cancel(@PathVariable Long id) { return service.cancel(id); }
  private Long actor(JwtAuthenticationToken auth) { return Long.parseLong(auth.getName()); }
}
