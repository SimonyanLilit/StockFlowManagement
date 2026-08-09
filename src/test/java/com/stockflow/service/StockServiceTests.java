package com.stockflow.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.stockflow.domain.enums.MovementType;
import com.stockflow.entity.Product;
import com.stockflow.entity.StockLevel;
import com.stockflow.entity.StockMovement;
import com.stockflow.entity.Warehouse;
import com.stockflow.repository.StockLevelRepository;
import com.stockflow.repository.StockMovementRepository;
import com.stockflow.service.port.StockOperations;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

class StockServiceTests {
  private final StockLevelRepository levels = mock(StockLevelRepository.class);
  private final StockMovementRepository movements = mock(StockMovementRepository.class);
  private final StockService service = new StockService(levels, movements);

  @Test
  void receiptCreatesLevelAndMovement() {
    Product product = product(2L, "SKU-1");
    Warehouse warehouse = warehouse(3L);
    when(levels.findByProductIdAndWarehouseId(2L, 3L)).thenReturn(Optional.empty());

    service.receive(product, warehouse, new BigDecimal("4.000"), "PO-1", "Dock 1", 7L);

    ArgumentCaptor<StockLevel> savedLevel = ArgumentCaptor.forClass(StockLevel.class);
    verify(levels).save(savedLevel.capture());
    assertEquals(0, new BigDecimal("4.000").compareTo(savedLevel.getValue().getQuantity()));
    verify(movements).save(any(StockMovement.class));
  }

  @Test
  void issueValidatesEveryRequestBeforeChangingAnyLevel() {
    Warehouse warehouse = warehouse(3L);
    Product first = product(1L, "SKU-1");
    Product second = product(2L, "SKU-2");
    StockLevel firstLevel = level(first, warehouse, "10.000");
    StockLevel secondLevel = level(second, warehouse, "1.000");
    when(levels.findByProductIdAndWarehouseId(1L, 3L)).thenReturn(Optional.of(firstLevel));
    when(levels.findByProductIdAndWarehouseId(2L, 3L)).thenReturn(Optional.of(secondLevel));

    List<StockOperations.StockRequest> requests =
        List.of(
            new StockOperations.StockRequest(first, new BigDecimal("5.000")),
            new StockOperations.StockRequest(second, new BigDecimal("2.000")));

    assertThrows(
        IllegalArgumentException.class,
        () -> service.issueAll(requests, warehouse, "SO-1", null, 7L));

    assertEquals(0, new BigDecimal("10.000").compareTo(firstLevel.getQuantity()));
    assertEquals(0, new BigDecimal("1.000").compareTo(secondLevel.getQuantity()));
    verifyNoInteractions(movements);
  }

  @Test
  void issueDeductsStockAndRecordsSaleMovement() {
    Warehouse warehouse = warehouse(3L);
    Product product = product(2L, "SKU-1");
    StockLevel level = level(product, warehouse, "12.000");
    when(levels.findByProductIdAndWarehouseId(2L, 3L)).thenReturn(Optional.of(level));

    service.issueAll(
        List.of(new StockOperations.StockRequest(product, new BigDecimal("10.000"))),
        warehouse,
        "SO-1",
        null,
        7L);

    assertEquals(0, new BigDecimal("2.000").compareTo(level.getQuantity()));
    ArgumentCaptor<StockMovement> movement = ArgumentCaptor.forClass(StockMovement.class);
    verify(movements).save(movement.capture());
    assertEquals(
        MovementType.SALE, ReflectionTestUtils.getField(movement.getValue(), "movementType"));
    assertEquals(
        0,
        new BigDecimal("-10.000")
            .compareTo(
                (BigDecimal) ReflectionTestUtils.getField(movement.getValue(), "quantityChange")));
  }

  private StockLevel level(Product product, Warehouse warehouse, String quantity) {
    StockLevel level = new StockLevel(product, warehouse);
    level.setQuantity(new BigDecimal(quantity));
    return level;
  }

  private Product product(Long id, String sku) {
    Product product =
        new Product(sku, "Widget", null, null, "UNIT", BigDecimal.ONE, BigDecimal.ZERO);
    ReflectionTestUtils.setField(product, "id", id);
    return product;
  }

  private Warehouse warehouse(Long id) {
    Warehouse warehouse = new Warehouse("MAIN", "Main", null);
    ReflectionTestUtils.setField(warehouse, "id", id);
    return warehouse;
  }
}
