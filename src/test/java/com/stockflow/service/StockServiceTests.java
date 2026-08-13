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
import org.springframework.context.ApplicationEventPublisher;
import com.stockflow.event.StockChangedEvent;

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
    void publishesStockEventForAfterCommitDelivery() {
        ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
        StockService publishingService = new StockService(levels, movements, events);
        Product product = product(2L, "SKU-1");
        Warehouse warehouse = warehouse(3L);
        when(levels.findByProductIdAndWarehouseId(2L, 3L)).thenReturn(Optional.empty());

        publishingService.receive(product, warehouse, new BigDecimal("4"), "PO-1", null, 7L);

        ArgumentCaptor<StockChangedEvent> event = ArgumentCaptor.forClass(StockChangedEvent.class);
        verify(events).publishEvent(event.capture());
        assertEquals("SKU-1", event.getValue().productSku());
        assertEquals(0, new BigDecimal("4").compareTo(event.getValue().quantityAfter()));
        assertEquals(MovementType.PURCHASE_RECEIPT, event.getValue().movementType());
    }

    @Test
    void rejectsFractionalQuantityBeforeChangingStock() {
        Product product = product(2L, "SKU-1");
        Warehouse warehouse = warehouse(3L);

        var exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () ->
                                service.receive(
                                        product, warehouse, new BigDecimal("1.5"), "PO-1", null, 7L));

        assertEquals("Quantity must be a whole number", exception.getMessage());
        verifyNoInteractions(levels, movements);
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

    @Test
    void transferMovesStockAndCreatesPairedMovements() {
        Product product = product(2L, "SKU-1");
        Warehouse source = warehouse(3L);
        Warehouse destination = warehouse(4L);
        StockLevel sourceLevel = level(product, source, "12.000");
        StockLevel destinationLevel = level(product, destination, "3.000");
        when(levels.findByProductIdAndWarehouseId(2L, 3L)).thenReturn(Optional.of(sourceLevel));
        when(levels.findByProductIdAndWarehouseId(2L, 4L)).thenReturn(Optional.of(destinationLevel));

        service.transferAll(
                List.of(new StockOperations.StockRequest(product, new BigDecimal("5.000"))),
                source, destination, "TR-1", null, 7L);

        assertEquals(0, new BigDecimal("7.000").compareTo(sourceLevel.getQuantity()));
        assertEquals(0, new BigDecimal("8.000").compareTo(destinationLevel.getQuantity()));
        ArgumentCaptor<StockMovement> movement = ArgumentCaptor.forClass(StockMovement.class);
        verify(movements, times(2)).save(movement.capture());
        assertEquals(
                List.of(MovementType.TRANSFER_OUT, MovementType.TRANSFER_IN),
                movement.getAllValues().stream()
                        .map(value -> (MovementType) ReflectionTestUtils.getField(value, "movementType"))
                        .toList());
    }

    @Test
    void transferValidatesAllSourceStockBeforeChangingBalances() {
        Warehouse source = warehouse(3L);
        Warehouse destination = warehouse(4L);
        Product first = product(1L, "SKU-1");
        Product second = product(2L, "SKU-2");
        StockLevel firstSource = level(first, source, "10.000");
        StockLevel firstDestination = level(first, destination, "1.000");
        StockLevel secondSource = level(second, source, "1.000");
        when(levels.findByProductIdAndWarehouseId(1L, 3L)).thenReturn(Optional.of(firstSource));
        when(levels.findByProductIdAndWarehouseId(1L, 4L)).thenReturn(Optional.of(firstDestination));
        when(levels.findByProductIdAndWarehouseId(2L, 3L)).thenReturn(Optional.of(secondSource));

        assertThrows(
                IllegalArgumentException.class,
                () -> service.transferAll(
                        List.of(
                                new StockOperations.StockRequest(first, new BigDecimal("5.000")),
                                new StockOperations.StockRequest(second, new BigDecimal("2.000"))),
                        source, destination, "TR-1", null, 7L));

        assertEquals(0, new BigDecimal("10.000").compareTo(firstSource.getQuantity()));
        assertEquals(0, new BigDecimal("1.000").compareTo(firstDestination.getQuantity()));
        verifyNoInteractions(movements);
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
