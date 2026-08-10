package com.stockflow.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.stockflow.domain.enums.SalesOrderStatus;
import com.stockflow.entity.*;
import com.stockflow.exception.BusinessRuleException;
import com.stockflow.repository.*;
import com.stockflow.service.port.StockOperations;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class SalesServiceTests {
  private final CustomerRepository customers = mock(CustomerRepository.class);
  private final SalesOrderRepository orders = mock(SalesOrderRepository.class);
  private final ProductRepository products = mock(ProductRepository.class);
  private final WarehouseRepository warehouses = mock(WarehouseRepository.class);
  private final StockOperations stock = mock(StockOperations.class);
  private final SalesService service =
      new SalesService(customers, orders, products, warehouses, stock);

  @Test
  void completionDeductsStockCreatesSaleMovementAndCompletesOrder() {
    SalesOrder order = submittedOrder(new BigDecimal("10.000"));
    when(orders.findByIdForUpdate(10L)).thenReturn(Optional.of(order));
    var result = service.complete(10L, 7L);
    assertEquals("COMPLETED", result.status());
    verify(stock).issueAll(anyList(), eq(order.getWarehouse()), eq("SO-000010"), isNull(), eq(7L));
  }

  @Test
  void insufficientStockChangesNothing() {
    SalesOrder order = submittedOrder(new BigDecimal("10.000"));
    when(orders.findByIdForUpdate(10L)).thenReturn(Optional.of(order));
    doThrow(new IllegalArgumentException("Insufficient stock for SKU-1"))
        .when(stock)
        .issueAll(anyList(), eq(order.getWarehouse()), anyString(), isNull(), eq(7L));
    assertThrows(IllegalArgumentException.class, () -> service.complete(10L, 7L));
    assertEquals(SalesOrderStatus.SUBMITTED, order.getStatus());
  }

  @Test
  void cancellationClosesASubmittedOrderWithoutChangingStock() {
    SalesOrder order = submittedOrder(new BigDecimal("2.000"));
    when(orders.findByIdForUpdate(10L)).thenReturn(Optional.of(order));

    var result = service.cancel(10L);

    assertEquals("CANCELLED", result.status());
    verifyNoInteractions(stock);
  }

  @Test
  void cancellationRejectsACompletedOrder() {
    SalesOrder order = submittedOrder(new BigDecimal("2.000"));
    ReflectionTestUtils.setField(order, "status", SalesOrderStatus.COMPLETED);
    when(orders.findByIdForUpdate(10L)).thenReturn(Optional.of(order));

    assertThrows(BusinessRuleException.class, () -> service.cancel(10L));
    assertEquals(SalesOrderStatus.COMPLETED, order.getStatus());
  }

  private SalesOrder submittedOrder(BigDecimal quantity) {
    Customer customer = new Customer("CUS-000001", "Acme", null, null, null, null);
    ReflectionTestUtils.setField(customer, "id", 1L);
    Warehouse warehouse = new Warehouse("MAIN", "Main", null);
    ReflectionTestUtils.setField(warehouse, "id", 3L);
    Product product =
        new Product("SKU-1", "Widget", null, null, "UNIT", BigDecimal.ONE, BigDecimal.ZERO);
    ReflectionTestUtils.setField(product, "id", 2L);
    SalesOrder order = new SalesOrder("SO-000010", customer, warehouse, LocalDate.now(), null, 7L);
    ReflectionTestUtils.setField(order, "id", 10L);
    order.replaceItems(List.of(new SalesOrderItem(product, quantity, new BigDecimal("2.50"))));
    order.submit();
    return order;
  }
}
