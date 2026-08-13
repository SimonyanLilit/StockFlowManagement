package com.stockflow.controller;

import com.stockflow.domain.enums.SalesOrderStatus;
import com.stockflow.dto.request.*;
import com.stockflow.dto.response.*;
import com.stockflow.service.SalesService;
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
 * Exposes HTTP endpoints for sales operations.
 */
@RestController
@RequestMapping("/api/v1/sales")
@Tag(name = "Sales")
@SecurityRequirement(name = "bearerAuth")
public class SalesController {
    private final SalesService service;
    private final RealtimeOperationPublisher realtime;

    public SalesController(SalesService service, RealtimeOperationPublisher realtime) {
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
    public Page<SalesOrderResponse> orders(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) SalesOrderStatus status,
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
    public SalesOrderResponse order(@PathVariable Long id) {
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
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER','SALES_EMPLOYEE')")
    public SalesOrderResponse createOrder(
            @Valid @RequestBody SalesOrderRequest r, JwtAuthenticationToken auth) {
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
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER','SALES_EMPLOYEE')")
    public SalesOrderResponse updateOrder(
            @PathVariable Long id, @Valid @RequestBody SalesOrderRequest r) {
        return live(service.updateOrder(id, r));
    }

    /**
     * Submits a draft order for further processing.
     *
     * @param id identifier of the requested record
     * @return result produced by the operation
     */
    @PostMapping("/orders/{id}/submit")
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER','SALES_EMPLOYEE')")
    public SalesOrderResponse submit(@PathVariable Long id) {
        return live(service.submit(id));
    }

    /**
     * Completes a submitted sales order and deducts stock atomically.
     *
     * @param id   identifier of the requested record
     * @param auth authenticated JWT principal
     * @return result produced by the operation
     */
    @PostMapping("/orders/{id}/complete")
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER','SALES_EMPLOYEE')")
    public SalesOrderResponse complete(@PathVariable Long id, JwtAuthenticationToken auth) {
        return live(service.complete(id, actor(auth)));
    }

    @PostMapping("/orders/{id}/cancel")
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER','SALES_EMPLOYEE')")
    public SalesOrderResponse cancel(@PathVariable Long id) {
        return live(service.cancel(id));
    }

    private Long actor(JwtAuthenticationToken auth) {
        return Long.parseLong(auth.getName());
    }

    private SalesOrderResponse live(SalesOrderResponse value) {
        realtime.orderStatus("SALE", value.id(), value.orderNumber(), value.status());
        return value;
    }
}
