package com.stockflow.service;

import com.stockflow.domain.enums.WarehouseTransferStatus;
import com.stockflow.dto.request.*;
import com.stockflow.dto.response.WarehouseTransferResponse;
import com.stockflow.entity.*;
import com.stockflow.exception.*;
import com.stockflow.repository.*;
import com.stockflow.service.port.StockOperations;
import java.util.*;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.transaction.annotation.Transactional;

/** Coordinates transfer lifecycle and atomic stock movement. */
@Service
public class WarehouseTransferService {
  private static final Logger log = LoggerFactory.getLogger(WarehouseTransferService.class);
  private final WarehouseTransferRepository transfers;
  private final WarehouseRepository warehouses;
  private final ProductRepository products;
  private final StockOperations stock;

  public WarehouseTransferService(WarehouseTransferRepository transfers, WarehouseRepository warehouses, ProductRepository products, StockOperations stock) {
    this.transfers = transfers; this.warehouses = warehouses; this.products = products; this.stock = stock;
  }

  @Transactional(readOnly = true)
  public Page<WarehouseTransferResponse> transfers(String q, WarehouseTransferStatus status, int page, int size) {
    return transfers.search(q == null ? "" : q.trim(), status,
        PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100), Sort.by(Sort.Direction.DESC, "createdAt", "id")))
        .map(WarehouseTransferResponse::from);
  }

  @Transactional(readOnly = true)
  public WarehouseTransferResponse transfer(Long id) {
    return WarehouseTransferResponse.from(transfers.findById(id).orElseThrow(() -> notFound()));
  }

  @Transactional
  public WarehouseTransferResponse create(WarehouseTransferRequest request, Long actor) {
    WarehouseTransfer transfer = new WarehouseTransfer("TR-%06d".formatted(transfers.nextTransferNumber()),
        activeWarehouse(request.sourceWarehouseId()), activeWarehouse(request.destinationWarehouseId()), clean(request.notes()), actor);
    transfer.replaceItems(items(request.items()));
    return WarehouseTransferResponse.from(transfers.save(transfer));
  }

  @Transactional
  public WarehouseTransferResponse update(Long id, WarehouseTransferRequest request) {
    WarehouseTransfer transfer = locked(id);
    transfer.updateDraft(activeWarehouse(request.sourceWarehouseId()), activeWarehouse(request.destinationWarehouseId()), clean(request.notes()));
    transfer.replaceItems(items(request.items()));
    return WarehouseTransferResponse.from(transfer);
  }

  @Transactional public WarehouseTransferResponse submit(Long id) { WarehouseTransfer t=locked(id); t.submit(); log.info("Warehouse transfer submitted transferId={} transferNumber={}", t.getId(), t.getTransferNumber()); return WarehouseTransferResponse.from(t); }
  @Transactional public WarehouseTransferResponse approve(Long id, Long actor) { WarehouseTransfer t=locked(id); t.approve(actor); log.info("Warehouse transfer approved transferId={} transferNumber={} actorId={}", t.getId(), t.getTransferNumber(), actor); return WarehouseTransferResponse.from(t); }
  @Transactional public WarehouseTransferResponse cancel(Long id) { WarehouseTransfer t=locked(id); t.cancel(); log.info("Warehouse transfer cancelled transferId={} transferNumber={}", t.getId(), t.getTransferNumber()); return WarehouseTransferResponse.from(t); }

  @Transactional
  public WarehouseTransferResponse complete(Long id, Long actor) {
    WarehouseTransfer transfer = locked(id);
    stock.transferAll(transfer.getItems().stream().map(i -> new StockOperations.StockRequest(i.getProduct(), i.getQuantity())).toList(),
        transfer.getSourceWarehouse(), transfer.getDestinationWarehouse(), transfer.getTransferNumber(), transfer.getNotes(), actor);
    transfer.complete(actor);
    log.info("Warehouse transfer completed transferId={} transferNumber={} actorId={}", transfer.getId(), transfer.getTransferNumber(), actor);
    return WarehouseTransferResponse.from(transfer);
  }

  private List<WarehouseTransferItem> items(List<WarehouseTransferItemRequest> values) {
    Set<Long> ids = new HashSet<>();
    return values.stream().map(value -> {
      if (!ids.add(value.productId())) throw new BusinessRuleException("A product can appear only once per transfer");
      Product product = products.findById(value.productId()).filter(Product::isActive)
          .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.PRODUCT_NOT_FOUND, "Product not found"));
      return new WarehouseTransferItem(product, value.quantity());
    }).toList();
  }
  private Warehouse activeWarehouse(Long id) { return warehouses.findById(id).filter(Warehouse::isActive).orElseThrow(() -> new ResourceNotFoundException(ErrorCode.WAREHOUSE_NOT_FOUND, "Warehouse not found")); }
  private WarehouseTransfer locked(Long id) { return transfers.findByIdForUpdate(id).orElseThrow(this::notFound); }
  private ResourceNotFoundException notFound() { return new ResourceNotFoundException(ErrorCode.TRANSFER_NOT_FOUND, "Warehouse transfer not found"); }
  private String clean(String value) { return value == null || value.isBlank() ? null : value.trim(); }
}
