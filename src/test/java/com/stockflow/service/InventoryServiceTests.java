package com.stockflow.service;

import com.stockflow.dto.request.CategoryRequest;
import com.stockflow.repository.*;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class InventoryServiceTests {
    private final ProductRepository products = mock(ProductRepository.class);
    private final CategoryRepository categories = mock(CategoryRepository.class);
    private final WarehouseRepository warehouses = mock(WarehouseRepository.class);
    private final StockLevelRepository levels = mock(StockLevelRepository.class);
    private final StockMovementRepository movements = mock(StockMovementRepository.class);
    private final InventoryService service = new InventoryService(products, categories, warehouses, levels, movements);

    @Test
    void rejectsDuplicateCategoryNames() {
        when(categories.existsByNameIgnoreCase("Hardware")).thenReturn(true);
        assertThrows(IllegalArgumentException.class,
                () -> service.createCategory(new CategoryRequest("Hardware", null)));
        verify(categories, never()).save(any());
    }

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
