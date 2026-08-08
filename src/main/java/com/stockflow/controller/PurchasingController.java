package com.stockflow.controller;
import com.stockflow.dto.request.*; import com.stockflow.dto.response.*; import com.stockflow.entity.PurchaseOrderStatus; import com.stockflow.service.PurchasingService;
import jakarta.validation.Valid; import org.springframework.data.domain.Page; import org.springframework.http.*; import org.springframework.security.access.prepost.PreAuthorize; import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken; import org.springframework.web.bind.annotation.*; import java.util.List;
@RestController @RequestMapping("/api/v1/purchasing")
public class PurchasingController {
 private final PurchasingService service; public PurchasingController(PurchasingService service){this.service=service;}
 @GetMapping("/suppliers") public Page<SupplierResponse> suppliers(@RequestParam(required=false)String q,@RequestParam(defaultValue="0")int page,@RequestParam(defaultValue="20")int size){return service.suppliers(q,page,size);}
 @GetMapping("/suppliers/active") public List<SupplierResponse> activeSuppliers(){return service.activeSuppliers();}
 @PostMapping("/suppliers") @ResponseStatus(HttpStatus.CREATED) @PreAuthorize("hasAnyRole('ADMIN','MANAGER')") public SupplierResponse createSupplier(@Valid @RequestBody SupplierRequest r){return service.createSupplier(r);}
 @PutMapping("/suppliers/{id}") @PreAuthorize("hasAnyRole('ADMIN','MANAGER')") public SupplierResponse updateSupplier(@PathVariable Long id,@Valid @RequestBody SupplierRequest r){return service.updateSupplier(id,r);}
 @GetMapping("/orders") public Page<PurchaseOrderResponse> orders(@RequestParam(required=false)String q,@RequestParam(required=false)PurchaseOrderStatus status,@RequestParam(defaultValue="0")int page,@RequestParam(defaultValue="20")int size){return service.orders(q,status,page,size);}
 @GetMapping("/orders/{id}") public PurchaseOrderResponse order(@PathVariable Long id){return service.order(id);}
 @PostMapping("/orders") @ResponseStatus(HttpStatus.CREATED) @PreAuthorize("hasAnyRole('ADMIN','MANAGER')") public PurchaseOrderResponse createOrder(@Valid @RequestBody PurchaseOrderRequest r,JwtAuthenticationToken auth){return service.createOrder(r,actor(auth));}
 @PutMapping("/orders/{id}") @PreAuthorize("hasAnyRole('ADMIN','MANAGER')") public PurchaseOrderResponse updateOrder(@PathVariable Long id,@Valid @RequestBody PurchaseOrderRequest r){return service.updateOrder(id,r);}
 @PostMapping("/orders/{id}/submit") @PreAuthorize("hasAnyRole('ADMIN','MANAGER')") public PurchaseOrderResponse submit(@PathVariable Long id){return service.submit(id);}
 @PostMapping("/orders/{id}/approve") @PreAuthorize("hasAnyRole('ADMIN','MANAGER')") public PurchaseOrderResponse approve(@PathVariable Long id,JwtAuthenticationToken auth){return service.approve(id,actor(auth));}
 @PostMapping("/orders/{id}/receive") @PreAuthorize("hasAnyRole('ADMIN','MANAGER','WAREHOUSE_EMPLOYEE')") public PurchaseOrderResponse receive(@PathVariable Long id,@Valid @RequestBody PurchaseReceiptRequest r,JwtAuthenticationToken auth){return service.receive(id,r,actor(auth));}
 private Long actor(JwtAuthenticationToken auth){return Long.parseLong(auth.getName());}
}
