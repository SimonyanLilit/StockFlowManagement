package com.stockflow.service;

import com.stockflow.domain.enums.SalesOrderStatus;
import com.stockflow.dto.request.*;
import com.stockflow.dto.response.*;
import com.stockflow.entity.*;
import com.stockflow.exception.BusinessRuleException;
import com.stockflow.exception.ErrorCode;
import com.stockflow.exception.ResourceNotFoundException;
import com.stockflow.repository.*;
import com.stockflow.service.port.StockOperations;

import java.util.*;

import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.transaction.annotation.Transactional;

/**
 * Coordinates sales business operations and transactional rules.
 */
@Service
public class SalesService {
    private static final Logger log = LoggerFactory.getLogger(SalesService.class);
    private final CustomerRepository customers;
    private final SalesOrderRepository orders;
    private final ProductRepository products;
    private final WarehouseRepository warehouses;
    private final StockOperations stock;

    public SalesService(
            CustomerRepository customers,
            SalesOrderRepository orders,
            ProductRepository products,
            WarehouseRepository warehouses,
            StockOperations stock) {
        this.customers = customers;
        this.orders = orders;
        this.products = products;
        this.warehouses = warehouses;
        this.stock = stock;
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
    @Transactional(readOnly = true)
    public Page<SalesOrderResponse> orders(String q, SalesOrderStatus status, int page, int size) {
        return orders
                .search(
                        q == null ? "" : q.trim(),
                        status,
                        PageRequest.of(
                                Math.max(0, page),
                                Math.min(Math.max(size, 1), 100),
                                Sort.by(Sort.Direction.DESC, "orderDate", "id")))
                .map(SalesOrderResponse::from);
    }

    /**
     * Returns one order by identifier.
     *
     * @param id identifier of the requested record
     * @return result produced by the operation
     */
    @Transactional(readOnly = true)
    public SalesOrderResponse order(Long id) {
        return SalesOrderResponse.from(
                orders
                        .findById(id)
                        .orElseThrow(
                                () ->
                                        new ResourceNotFoundException(
                                                ErrorCode.SALES_ORDER_NOT_FOUND, "Sales order not found")));
    }

    /**
     * Creates order after validation.
     *
     * @param r     validated request payload
     * @param actor identifier of the user performing the operation
     * @return result produced by the operation
     */
    @Transactional
    public SalesOrderResponse createOrder(SalesOrderRequest r, Long actor) {
        Customer c = activeCustomer(r.customerId());
        Warehouse w = activeWarehouse(r.warehouseId());
        SalesOrder so =
                new SalesOrder(
                        "SO-%06d".formatted(orders.nextOrderNumber()),
                        c,
                        w,
                        r.orderDate(),
                        clean(r.notes()),
                        actor);
        so.replaceItems(items(r.items()));
        return SalesOrderResponse.from(orders.save(so));
    }

    /**
     * Updates order after validation.
     *
     * @param id identifier of the requested record
     * @param r  validated request payload
     * @return result produced by the operation
     */
    @Transactional
    public SalesOrderResponse updateOrder(Long id, SalesOrderRequest r) {
        SalesOrder so = locked(id);
        so.updateDraft(
                activeCustomer(r.customerId()),
                activeWarehouse(r.warehouseId()),
                r.orderDate(),
                clean(r.notes()));
        so.replaceItems(items(r.items()));
        return SalesOrderResponse.from(so);
    }

    /**
     * Submits a draft order for further processing.
     *
     * @param id identifier of the requested record
     * @return result produced by the operation
     */
    @Transactional
    public SalesOrderResponse submit(Long id) {
        SalesOrder so = locked(id);
        so.submit();
        log.info("Sales order submitted orderId={} orderNumber={}", so.getId(), so.getOrderNumber());
        return SalesOrderResponse.from(so);
    }

    /**
     * Completes a submitted sales order and deducts stock atomically.
     *
     * @param id    identifier of the requested record
     * @param actor identifier of the user performing the operation
     * @return result produced by the operation
     */
    @Transactional
    public SalesOrderResponse complete(Long id, Long actor) {
        SalesOrder so = locked(id);
        if (so.getStatus() != SalesOrderStatus.SUBMITTED)
            throw new BusinessRuleException("Only submitted sales orders can be completed");
        List<StockOperations.StockRequest> issues =
                so.getItems().stream()
                        .map(item -> new StockOperations.StockRequest(item.getProduct(), item.getQuantity()))
                        .toList();
        stock.issueAll(issues, so.getWarehouse(), so.getOrderNumber(), clean(so.getNotes()), actor);
        so.complete(actor);
        log.info("Sales order completed orderId={} orderNumber={} actorId={}", so.getId(), so.getOrderNumber(), actor);
        return SalesOrderResponse.from(so);
    }

    @Transactional
    public SalesOrderResponse cancel(Long id) {
        SalesOrder so = locked(id);
        so.cancel();
        log.info("Sales order cancelled orderId={} orderNumber={}", so.getId(), so.getOrderNumber());
        return SalesOrderResponse.from(so);
    }

    private List<SalesOrderItem> items(List<SalesOrderItemRequest> values) {
        Set<Long> ids = new HashSet<>();
        return values.stream()
                .map(
                        v -> {
                            if (!ids.add(v.productId()))
                                throw new BusinessRuleException("A product can appear only once per order");
                            Product p =
                                    products
                                            .findById(v.productId())
                                            .filter(Product::isActive)
                                            .orElseThrow(
                                                    () ->
                                                            new ResourceNotFoundException(
                                                                    ErrorCode.PRODUCT_NOT_FOUND, "Product not found"));
                            return new SalesOrderItem(p, v.quantity(), v.unitPrice());
                        })
                .toList();
    }

    private SalesOrder locked(Long id) {
        return orders
                .findByIdForUpdate(id)
                .orElseThrow(
                        () ->
                                new ResourceNotFoundException(
                                        ErrorCode.SALES_ORDER_NOT_FOUND, "Sales order not found"));
    }

    private Customer activeCustomer(Long id) {
        return customers
                .findById(id)
                .filter(Customer::isActive)
                .orElseThrow(
                        () ->
                                new ResourceNotFoundException(ErrorCode.CUSTOMER_NOT_FOUND, "Customer not found"));
    }

    private Warehouse activeWarehouse(Long id) {
        return warehouses
                .findById(id)
                .filter(Warehouse::isActive)
                .orElseThrow(
                        () ->
                                new ResourceNotFoundException(
                                        ErrorCode.WAREHOUSE_NOT_FOUND, "Warehouse not found"));
    }

    private String clean(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
