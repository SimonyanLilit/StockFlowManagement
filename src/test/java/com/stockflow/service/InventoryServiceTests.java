package com.stockflow.service;

import static org.mockito.Mockito.*;

import com.stockflow.repository.ProductRepository;
import com.stockflow.repository.WarehouseRepository;
import com.stockflow.repository.StockMovementRepository;
import com.stockflow.service.port.StockOperations;
import org.junit.jupiter.api.Test;

class InventoryServiceTests {
  private final ProductRepository products = mock(ProductRepository.class);
  private final WarehouseRepository warehouses = mock(WarehouseRepository.class);
  private final StockOperations stock = mock(StockOperations.class);
  private final StockMovementRepository movements = mock(StockMovementRepository.class);
  private final InventoryService service = new InventoryService(products, warehouses, stock, movements);

  @Test
  void summaryUsesRepositoryCounts() {
    when(products.count()).thenReturn(12L);
    when(products.countLowStock()).thenReturn(3L);
    when(warehouses.count()).thenReturn(2L);
    var result = service.summary();
    org.junit.jupiter.api.Assertions.assertEquals(12, result.products());
    org.junit.jupiter.api.Assertions.assertEquals(3, result.lowStock());
    org.junit.jupiter.api.Assertions.assertEquals(2, result.warehouses());
  }
}
