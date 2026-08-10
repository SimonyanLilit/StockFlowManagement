package com.stockflow.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.stockflow.dto.request.*;
import com.stockflow.entity.*;
import com.stockflow.repository.*;
import com.stockflow.service.port.StockOperations;
import java.math.BigDecimal;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class WarehouseTransferServiceTests {
  private final WarehouseTransferRepository transfers = mock(WarehouseTransferRepository.class);
  private final WarehouseRepository warehouses = mock(WarehouseRepository.class);
  private final ProductRepository products = mock(ProductRepository.class);
  private final StockOperations stock = mock(StockOperations.class);
  private final WarehouseTransferService service = new WarehouseTransferService(transfers, warehouses, products, stock);

  @Test
  void completionTransfersStockThenCompletesApprovedTransfer() {
    WarehouseTransfer transfer = approvedTransfer();
    when(transfers.findByIdForUpdate(10L)).thenReturn(Optional.of(transfer));

    var response = service.complete(10L, 9L);

    assertEquals("COMPLETED", response.status());
    verify(stock).transferAll(anyList(), eq(transfer.getSourceWarehouse()), eq(transfer.getDestinationWarehouse()), eq("TR-000010"), isNull(), eq(9L));
  }

  @Test
  void failedStockOperationLeavesTransferApproved() {
    WarehouseTransfer transfer = approvedTransfer();
    when(transfers.findByIdForUpdate(10L)).thenReturn(Optional.of(transfer));
    doThrow(new IllegalArgumentException("Insufficient stock"))
        .when(stock).transferAll(anyList(), any(), any(), anyString(), isNull(), eq(9L));

    assertThrows(IllegalArgumentException.class, () -> service.complete(10L, 9L));
    assertEquals("APPROVED", transfer.getStatus().name());
  }

  private WarehouseTransfer approvedTransfer() {
    Warehouse source = warehouse(1L, "SRC");
    Warehouse destination = warehouse(2L, "DST");
    Product product = new Product("SKU-1", "Widget", null, null, "UNIT", BigDecimal.ONE, BigDecimal.ZERO);
    ReflectionTestUtils.setField(product, "id", 3L);
    WarehouseTransfer transfer = new WarehouseTransfer("TR-000010", source, destination, null, 7L);
    ReflectionTestUtils.setField(transfer, "id", 10L);
    transfer.replaceItems(List.of(new WarehouseTransferItem(product, new BigDecimal("4.000"))));
    transfer.submit();
    transfer.approve(8L);
    return transfer;
  }
  private Warehouse warehouse(Long id, String code) {
    Warehouse warehouse = new Warehouse(code, code, null);
    ReflectionTestUtils.setField(warehouse, "id", id);
    return warehouse;
  }
}
