package com.stockflow.service;

import com.stockflow.domain.enums.PurchaseOrderStatus;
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
 * Coordinates purchasing business operations and transactional rules.
 */
@Service
public class PurchasingService {
    private static final Logger log = LoggerFactory.getLogger(PurchasingService.class);
    private final SupplierRepository suppliers;
    private final PurchaseOrderRepository orders;
    private final ProductRepository products;
    private final WarehouseRepository warehouses;
    private final StockOperations stock;

    public PurchasingService(
            SupplierRepository suppliers,
            PurchaseOrderRepository orders,
            ProductRepository products,
            WarehouseRepository warehouses,
            StockOperations stock) {
        this.suppliers = suppliers;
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
    public Page<PurchaseOrderResponse> orders(
            String q, PurchaseOrderStatus status, int page, int size) {
        return orders
                .search(
                        q == null ? "" : q.trim(),
                        status,
                        PageRequest.of(
                                Math.max(0, page),
                                Math.min(Math.max(size, 1), 100),
                                Sort.by(Sort.Direction.DESC, "orderDate", "id")))
                .map(PurchaseOrderResponse::from);
    }

    /**
     * Returns one order by identifier.
     *
     * @param id identifier of the requested record
     * @return result produced by the operation
     */
    @Transactional(readOnly = true)
    public PurchaseOrderResponse order(Long id) {
        return PurchaseOrderResponse.from(
                orders
                        .findById(id)
                        .orElseThrow(
                                () ->
                                        new ResourceNotFoundException(
                                                ErrorCode.PURCHASE_ORDER_NOT_FOUND, "Purchase order not found")));
    }

    /**
     * Creates order after validation.
     *
     * @param r     validated request payload
     * @param actor identifier of the user performing the operation
     * @return result produced by the operation
     */
    @Transactional
    public PurchaseOrderResponse createOrder(PurchaseOrderRequest r, Long actor) {
        validateDates(r);
        Supplier s =
                suppliers
                        .findById(r.supplierId())
                        .filter(Supplier::isActive)
                        .orElseThrow(
                                () ->
                                        new ResourceNotFoundException(
                                                ErrorCode.SUPPLIER_NOT_FOUND, "Supplier not found"));
        Warehouse w = activeWarehouse(r.warehouseId());
        PurchaseOrder po =
                new PurchaseOrder(
                        "PO-%06d".formatted(orders.nextOrderNumber()),
                        s,
                        w,
                        r.orderDate(),
                        r.expectedDate(),
                        clean(r.notes()),
                        actor);
        po.replaceItems(items(r.items()));
        return PurchaseOrderResponse.from(orders.save(po));
    }

    /**
     * Updates order after validation.
     *
     * @param id identifier of the requested record
     * @param r  validated request payload
     * @return result produced by the operation
     */
    @Transactional
    public PurchaseOrderResponse updateOrder(Long id, PurchaseOrderRequest r) {
        validateDates(r);
        PurchaseOrder po = locked(id);
        po.updateDraft(
                suppliers
                        .findById(r.supplierId())
                        .filter(Supplier::isActive)
                        .orElseThrow(
                                () ->
                                        new ResourceNotFoundException(
                                                ErrorCode.SUPPLIER_NOT_FOUND, "Supplier not found")),
                activeWarehouse(r.warehouseId()),
                r.orderDate(),
                r.expectedDate(),
                clean(r.notes()));
        po.replaceItems(items(r.items()));
        return PurchaseOrderResponse.from(po);
    }

    /**
     * Submits a draft order for further processing.
     *
     * @param id identifier of the requested record
     * @return result produced by the operation
     */
    @Transactional
    public PurchaseOrderResponse submit(Long id) {
        PurchaseOrder po = locked(id);
        po.submit();
        log.info("Purchase order submitted orderId={} orderNumber={}", po.getId(), po.getOrderNumber());
        return PurchaseOrderResponse.from(po);
    }

    /**
     * Approves a submitted purchase order.
     *
     * @param id    identifier of the requested record
     * @param actor identifier of the user performing the operation
     * @return result produced by the operation
     */
    @Transactional
    public PurchaseOrderResponse approve(Long id, Long actor) {
        PurchaseOrder po = locked(id);
        po.approve(actor);
        log.info("Purchase order approved orderId={} orderNumber={} actorId={}", po.getId(), po.getOrderNumber(), actor);
        return PurchaseOrderResponse.from(po);
    }

    @Transactional
    public PurchaseOrderResponse cancel(Long id) {
        PurchaseOrder po = locked(id);
        po.cancel();
        log.info("Purchase order cancelled orderId={} orderNumber={}", po.getId(), po.getOrderNumber());
        return PurchaseOrderResponse.from(po);
    }

    /**
     * Receives purchase-order quantities into inventory atomically.
     *
     * @param id    identifier of the requested record
     * @param r     validated request payload
     * @param actor identifier of the user performing the operation
     * @return result produced by the operation
     */
    @Transactional
    public PurchaseOrderResponse receive(Long id, PurchaseReceiptRequest r, Long actor) {
        PurchaseOrder po = locked(id);
        if (!po.canReceive())
            throw new BusinessRuleException("Only approved purchase orders can be received");
        Map<Long, PurchaseOrderItem> byId = new HashMap<>();
        po.getItems().forEach(item -> byId.put(item.getId(), item));
        Set<Long> seen = new HashSet<>();
        for (PurchaseReceiptItemRequest value : r.items()) {
            if (!seen.add(value.itemId())) throw new BusinessRuleException("Duplicate receipt item");
            PurchaseOrderItem item =
                    Optional.ofNullable(byId.get(value.itemId()))
                            .orElseThrow(
                                    () -> new BusinessRuleException("Receipt item does not belong to this order"));
            item.receive(value.quantity());
            stock.receive(
                    item.getProduct(),
                    po.getWarehouse(),
                    value.quantity(),
                    po.getOrderNumber(),
                    clean(r.notes()),
                    actor);
        }
        po.updateReceiptStatus();
        log.info("Purchase order receipt processed orderId={} orderNumber={} lineCount={} status={} actorId={}",
                po.getId(), po.getOrderNumber(), r.items().size(), po.getStatus(), actor);
        return PurchaseOrderResponse.from(po);
    }

    private List<PurchaseOrderItem> items(List<PurchaseOrderItemRequest> values) {
        Set<Long> ids = new HashSet<>();
        return values.stream()
                .map(
                        value -> {
                            if (!ids.add(value.productId()))
                                throw new BusinessRuleException("A product can appear only once per order");
                            Product p =
                                    products
                                            .findById(value.productId())
                                            .filter(Product::isActive)
                                            .orElseThrow(
                                                    () ->
                                                            new ResourceNotFoundException(
                                                                    ErrorCode.PRODUCT_NOT_FOUND, "Product not found"));
                            return new PurchaseOrderItem(p, value.quantity(), value.unitCost());
                        })
                .toList();
    }

    private void validateDates(PurchaseOrderRequest r) {
        if (r.expectedDate() != null && r.expectedDate().isBefore(r.orderDate()))
            throw new BusinessRuleException("Expected date cannot be before order date");
    }

    private PurchaseOrder locked(Long id) {
        return orders
                .findByIdForUpdate(id)
                .orElseThrow(
                        () ->
                                new ResourceNotFoundException(
                                        ErrorCode.PURCHASE_ORDER_NOT_FOUND, "Purchase order not found"));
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
