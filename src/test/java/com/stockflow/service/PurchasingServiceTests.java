package com.stockflow.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.stockflow.domain.enums.PurchaseOrderStatus;
import com.stockflow.dto.request.*;
import com.stockflow.entity.*;
import com.stockflow.exception.BusinessRuleException;
import com.stockflow.repository.*;
import com.stockflow.service.port.StockOperations;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class PurchasingServiceTests {
  private final SupplierRepository suppliers = mock(SupplierRepository.class);
  private final PurchaseOrderRepository orders = mock(PurchaseOrderRepository.class);
  private final ProductRepository products = mock(ProductRepository.class);
  private final WarehouseRepository warehouses = mock(WarehouseRepository.class);
  private final StockOperations stock = mock(StockOperations.class);
  private final PurchasingService service =
      new PurchasingService(suppliers, orders, products, warehouses, stock);

  @Test
  void receiptIncreasesStockCreatesMovementAndMarksPartial() {
    PurchaseOrder po = approvedOrder();
    PurchaseOrderItem item = po.getItems().getFirst();
    when(orders.findByIdForUpdate(10L)).thenReturn(Optional.of(po));
    service.receive(
        10L,
        new PurchaseReceiptRequest(
            List.of(new PurchaseReceiptItemRequest(20L, new BigDecimal("4.000"))), "Dock 1"),
        7L);
    verify(stock)
        .receive(
            eq(item.getProduct()),
            eq(po.getWarehouse()),
            eq(new BigDecimal("4.000")),
            eq("PO-000010"),
            eq("Dock 1"),
            eq(7L));
    assertEquals(PurchaseOrderStatus.PARTIALLY_RECEIVED, po.getStatus());
    assertEquals(0, new BigDecimal("4.000").compareTo(item.getReceivedQuantity()));
  }

  @Test
  void rejectsOverReceiptBeforeChangingStock() {
    PurchaseOrder po = approvedOrder();
    when(orders.findByIdForUpdate(10L)).thenReturn(Optional.of(po));
    assertThrows(
        IllegalArgumentException.class,
        () ->
            service.receive(
                10L,
                new PurchaseReceiptRequest(
                    List.of(new PurchaseReceiptItemRequest(20L, new BigDecimal("11.000"))), null),
                7L));
    verifyNoInteractions(stock);
  }

  @Test
  void validatesExpectedDate() {
    assertThrows(
        IllegalArgumentException.class,
        () ->
            service.createOrder(
                new PurchaseOrderRequest(
                    1L,
                    2L,
                    LocalDate.of(2026, 8, 10),
                    LocalDate.of(2026, 8, 9),
                    null,
                    List.of(new PurchaseOrderItemRequest(2L, BigDecimal.ONE, BigDecimal.ONE))),
                7L));
    verifyNoInteractions(suppliers, orders);
  }

  @Test
  void cancellationClosesAnApprovedOrderWithoutChangingStock() {
    PurchaseOrder order = approvedOrder();
    when(orders.findByIdForUpdate(10L)).thenReturn(Optional.of(order));

    var result = service.cancel(10L);

    assertEquals("CANCELLED", result.status());
    verifyNoInteractions(stock);
  }

  @Test
  void cancellationRejectsAnOrderAfterReceivingHasStarted() {
    PurchaseOrder order = approvedOrder();
    ReflectionTestUtils.setField(order, "status", PurchaseOrderStatus.PARTIALLY_RECEIVED);
    when(orders.findByIdForUpdate(10L)).thenReturn(Optional.of(order));

    assertThrows(BusinessRuleException.class, () -> service.cancel(10L));
    assertEquals(PurchaseOrderStatus.PARTIALLY_RECEIVED, order.getStatus());
  }

  private PurchaseOrder approvedOrder() {
    Supplier supplier = new Supplier("Acme", null, null, null, null);
    ReflectionTestUtils.setField(supplier, "id", 1L);
    Warehouse warehouse = new Warehouse("MAIN", "Main", null);
    ReflectionTestUtils.setField(warehouse, "id", 3L);
    Product product =
        new Product("SKU-1", "Widget", null, null, "UNIT", BigDecimal.ONE, BigDecimal.ZERO);
    ReflectionTestUtils.setField(product, "id", 2L);
    PurchaseOrder po =
        new PurchaseOrder("PO-000010", supplier, warehouse, LocalDate.now(), null, null, 7L);
    ReflectionTestUtils.setField(po, "id", 10L);
    PurchaseOrderItem item =
        new PurchaseOrderItem(product, new BigDecimal("10.000"), new BigDecimal("2.50"));
    ReflectionTestUtils.setField(item, "id", 20L);
    po.replaceItems(List.of(item));
    ReflectionTestUtils.setField(po, "status", PurchaseOrderStatus.APPROVED);
    return po;
  }
}
