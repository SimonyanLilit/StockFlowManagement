package com.stockflow.service;

import com.stockflow.domain.enums.MovementType;
import com.stockflow.entity.Product;
import com.stockflow.entity.StockLevel;
import com.stockflow.entity.StockMovement;
import com.stockflow.entity.Warehouse;
import com.stockflow.exception.BusinessRuleException;
import com.stockflow.repository.StockLevelRepository;
import com.stockflow.repository.StockMovementRepository;
import com.stockflow.service.port.StockOperations;
import java.math.BigDecimal;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Owns stock-level mutation, validation, locking, and movement history. */
@Service
public class StockService implements StockOperations {
  private final StockLevelRepository levels;
  private final StockMovementRepository movements;

  public StockService(StockLevelRepository levels, StockMovementRepository movements) {
    this.levels = levels;
    this.movements = movements;
  }

  /** Applies one validated stock adjustment and returns its resulting quantities. */
  @Override
  @Transactional
  public StockAdjustment adjust(
      Product product,
      Warehouse warehouse,
      MovementType type,
      BigDecimal quantity,
      String reference,
      String notes,
      Long actor) {
    if (quantity.signum() == 0) {
      throw new BusinessRuleException("Quantity must not be zero");
    }
    BigDecimal change = normalizedChange(type, quantity);
    StockLevel level = findOrCreate(product, warehouse);
    BigDecimal after = apply(level, change);
    levels.save(level);
    record(product, warehouse, type, change, after, reference, notes, actor);
    return new StockAdjustment(change, after);
  }

  /** Receives stock and records the corresponding inventory movement. */
  @Override
  @Transactional
  public void receive(
      Product product,
      Warehouse warehouse,
      BigDecimal quantity,
      String reference,
      String notes,
      Long actor) {
    if (quantity.signum() <= 0) {
      throw new BusinessRuleException("Received quantity must be positive");
    }
    StockLevel level = findOrCreate(product, warehouse);
    BigDecimal after = apply(level, quantity);
    levels.save(level);
    record(
        product,
        warehouse,
        MovementType.PURCHASE_RECEIPT,
        quantity,
        after,
        reference,
        notes,
        actor);
  }

  /** Atomically validates and issues every requested product quantity. */
  @Override
  @Transactional
  public void issueAll(
      List<StockRequest> requests,
      Warehouse warehouse,
      String reference,
      String notes,
      Long actor) {
    List<StockRequest> sorted =
        requests.stream()
            .sorted(Comparator.comparing(request -> request.product().getId()))
            .toList();
    Map<Long, StockLevel> lockedLevels = new HashMap<>();
    Set<Long> productIds = new HashSet<>();
    for (StockRequest request : sorted) {
      if (request.quantity().signum() <= 0) {
        throw new BusinessRuleException("Issued quantity must be positive");
      }
      Product product = request.product();
      if (!productIds.add(product.getId())) {
        throw new BusinessRuleException("A product can be issued only once per operation");
      }
      StockLevel level =
          levels
              .findByProductIdAndWarehouseId(product.getId(), warehouse.getId())
              .orElseThrow(() -> insufficientStock(product));
      if (level.getQuantity().compareTo(request.quantity()) < 0) {
        throw insufficientStock(product);
      }
      lockedLevels.put(product.getId(), level);
    }
    for (StockRequest request : sorted) {
      Product product = request.product();
      BigDecimal change = request.quantity().negate();
      BigDecimal after = apply(lockedLevels.get(product.getId()), change);
      record(product, warehouse, MovementType.SALE, change, after, reference, notes, actor);
    }
  }

  private StockLevel findOrCreate(Product product, Warehouse warehouse) {
    return levels
        .findByProductIdAndWarehouseId(product.getId(), warehouse.getId())
        .orElseGet(() -> new StockLevel(product, warehouse));
  }

  private BigDecimal normalizedChange(MovementType type, BigDecimal quantity) {
    return switch (type) {
      case ISSUE -> quantity.abs().negate();
      case RECEIPT -> quantity.abs();
      case ADJUSTMENT, PURCHASE_RECEIPT, SALE -> quantity;
    };
  }

  private BigDecimal apply(StockLevel level, BigDecimal change) {
    BigDecimal after = level.getQuantity().add(change);
    if (after.signum() < 0) {
      throw new BusinessRuleException("Movement would make stock negative");
    }
    level.setQuantity(after);
    return after;
  }

  private void record(
      Product product,
      Warehouse warehouse,
      MovementType type,
      BigDecimal change,
      BigDecimal after,
      String reference,
      String notes,
      Long actor) {
    movements.save(
        new StockMovement(product, warehouse, type, change, after, reference, notes, actor));
  }

  private BusinessRuleException insufficientStock(Product product) {
    return new BusinessRuleException("Insufficient stock for " + product.getSku());
  }
}
