package com.stockflow.controller;

import com.stockflow.domain.enums.PurchaseOrderStatus;
import com.stockflow.dto.request.*;
import com.stockflow.dto.response.*;
import com.stockflow.service.PurchasingService;
import com.stockflow.service.RealtimeOperationPublisher;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.*;

/**
 * Exposes HTTP endpoints for purchasing operations.
 */
@RestController
@RequestMapping("/api/v1/purchasing")
@Tag(name = "Purchasing")
@SecurityRequirement(name = "bearerAuth")
public class PurchasingController {
    private final PurchasingService service;
    private final RealtimeOperationPublisher realtime;

    public PurchasingController(PurchasingService service, RealtimeOperationPublisher realtime) {
        this.service = service;
        this.realtime = realtime;
    }

    /**
     * Returns a filtered, paginated order list.
     *
     * @param q      optional text used to filter the results
     * @param status optional status used to filter the results
     * @param page   zero-based page index
     * @param size   maximum number of records requested per page
     * @return result produced by the operation
     */
    @GetMapping("/orders")
    public Page<PurchaseOrderResponse> orders(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) PurchaseOrderStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return service.orders(q, status, page, size);
    }

    /**
     * Returns one order by identifier.
     *
     * @param id identifier of the requested record
     * @return result produced by the operation
     */
    @GetMapping("/orders/{id}")
    public PurchaseOrderResponse order(@PathVariable Long id) {
        return service.order(id);
    }

    /**
     * Creates order after validation.
     *
     * @param r    validated request payload
     * @param auth authenticated JWT principal
     * @return result produced by the operation
     */
    @PostMapping("/orders")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
    public PurchaseOrderResponse createOrder(
            @Valid @RequestBody PurchaseOrderRequest r, JwtAuthenticationToken auth) {
        return live(service.createOrder(r, actor(auth)));
    }

    /**
     * Updates order after validation.
     *
     * @param id identifier of the requested record
     * @param r  validated request payload
     * @return result produced by the operation
     */
    @PutMapping("/orders/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
    public PurchaseOrderResponse updateOrder(
            @PathVariable Long id, @Valid @RequestBody PurchaseOrderRequest r) {
        return live(service.updateOrder(id, r));
    }

    /**
     * Submits a draft order for further processing.
     *
     * @param id identifier of the requested record
     * @return result produced by the operation
     */
    @PostMapping("/orders/{id}/submit")
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
    public PurchaseOrderResponse submit(@PathVariable Long id) {
        return live(service.submit(id));
    }

    /**
     * Approves a submitted purchase order.
     *
     * @param id   identifier of the requested record
     * @param auth authenticated JWT principal
     * @return result produced by the operation
     */
    @PostMapping("/orders/{id}/approve")
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
    public PurchaseOrderResponse approve(@PathVariable Long id, JwtAuthenticationToken auth) {
        return live(service.approve(id, actor(auth)));
    }

    @PostMapping("/orders/{id}/cancel")
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
    public PurchaseOrderResponse cancel(@PathVariable Long id) {
        return live(service.cancel(id));
    }

    /**
     * Receives purchase-order quantities into inventory atomically.
     *
     * @param id   identifier of the requested record
     * @param r    validated request payload
     * @param auth authenticated JWT principal
     * @return result produced by the operation
     */
    @PostMapping("/orders/{id}/receive")
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER','WAREHOUSE_EMPLOYEE')")
    public PurchaseOrderResponse receive(
            @PathVariable Long id,
            @Valid @RequestBody PurchaseReceiptRequest r,
            JwtAuthenticationToken auth) {
        return live(service.receive(id, r, actor(auth)));
    }

    private Long actor(JwtAuthenticationToken auth) {
        return Long.parseLong(auth.getName());
    }

    private PurchaseOrderResponse live(PurchaseOrderResponse value) {
        realtime.orderStatus("PURCHASE", value.id(), value.orderNumber(), value.status());
        return value;
    }
}
