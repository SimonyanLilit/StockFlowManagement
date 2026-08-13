package com.stockflow.service;

import com.stockflow.domain.enums.MovementType;
import com.stockflow.entity.Product;
import com.stockflow.entity.StockLevel;
import com.stockflow.entity.StockMovement;
import com.stockflow.entity.Warehouse;
import com.stockflow.event.StockChangedEvent;
import com.stockflow.exception.BusinessRuleException;
import com.stockflow.repository.StockLevelRepository;
import com.stockflow.repository.StockMovementRepository;
import com.stockflow.service.port.StockOperations;

import java.math.BigDecimal;
import java.util.*;

import org.springframework.stereotype.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.transaction.annotation.Transactional;

/**
 * Owns stock-level mutation, validation, locking, and movement history.
 */
@Service
public class StockService implements StockOperations {
    private static final Logger log = LoggerFactory.getLogger(StockService.class);
    private final StockLevelRepository levels;
    private final StockMovementRepository movements;
    private final ApplicationEventPublisher events;

    public StockService(StockLevelRepository levels, StockMovementRepository movements) {
        this(levels, movements, event -> {
        });
    }

    @org.springframework.beans.factory.annotation.Autowired
    public StockService(StockLevelRepository levels, StockMovementRepository movements, ApplicationEventPublisher events) {
        this.levels = levels;
        this.movements = movements;
        this.events = events;
    }

    /**
     * Applies one validated stock adjustment and returns its resulting quantities.
     *
     * @param product   product used by the operation
     * @param warehouse warehouse used by the operation
     * @param type      optional movement type used to filter the results
     * @param quantity  quantity used by the operation
     * @param reference reference used by the operation
     * @param notes     notes used by the operation
     * @param actor     identifier of the user performing the operation
     * @return result produced by the operation
     */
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
        requireWholeQuantity(quantity);
        if (quantity.signum() == 0) {
            throw new BusinessRuleException("Quantity must not be zero");
        }
        BigDecimal change = normalizedChange(type, quantity);
        StockLevel level = findOrCreate(product, warehouse);
        BigDecimal after = apply(level, change);
        levels.save(level);
        record(product, warehouse, type, change, after, reference, notes, actor);
        log.info("Stock adjusted productId={} warehouseId={} type={} change={} quantityAfter={} actorId={}",
                product.getId(), warehouse.getId(), type, change, after, actor);
        return new StockAdjustment(change, after);
    }

    /**
     * Receives stock and records the corresponding inventory movement.
     *
     * @param product   product used by the operation
     * @param warehouse warehouse used by the operation
     * @param quantity  quantity used by the operation
     * @param reference reference used by the operation
     * @param notes     notes used by the operation
     * @param actor     identifier of the user performing the operation
     */
    @Override
    @Transactional
    public void receive(
            Product product,
            Warehouse warehouse,
            BigDecimal quantity,
            String reference,
            String notes,
            Long actor) {
        requireWholeQuantity(quantity);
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
        log.info("Stock received productId={} warehouseId={} quantity={} quantityAfter={} reference={} actorId={}",
                product.getId(), warehouse.getId(), quantity, after, reference, actor);
    }

    /**
     * Atomically validates and issues every requested product quantity.
     *
     * @param requests  requests used by the operation
     * @param warehouse warehouse used by the operation
     * @param reference reference used by the operation
     * @param notes     notes used by the operation
     * @param actor     identifier of the user performing the operation
     */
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
            requireWholeQuantity(request.quantity());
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
        log.info("Stock issue completed warehouseId={} lineCount={} reference={} actorId={}",
                warehouse.getId(), sorted.size(), reference, actor);
    }

    /**
     * Atomically transfers every requested product between two warehouses.
     *
     * @param requests    requests used by the operation
     * @param source      source used by the operation
     * @param destination destination used by the operation
     * @param reference   reference used by the operation
     * @param notes       notes used by the operation
     * @param actor       identifier of the user performing the operation
     */
    @Override
    @Transactional
    public void transferAll(
            List<StockRequest> requests,
            Warehouse source,
            Warehouse destination,
            String reference,
            String notes,
            Long actor) {
        if (source.getId().equals(destination.getId())) {
            throw new BusinessRuleException("Source and destination warehouses must be different");
        }
        List<StockRequest> sorted =
                requests.stream().sorted(Comparator.comparing(r -> r.product().getId())).toList();
        Map<Long, StockLevel> sourceLevels = new HashMap<>();
        Map<Long, StockLevel> destinationLevels = new HashMap<>();
        Set<Long> productIds = new HashSet<>();
        for (StockRequest request : sorted) {
            requireWholeQuantity(request.quantity());
            if (request.quantity().signum() <= 0) {
                throw new BusinessRuleException("Transferred quantity must be positive");
            }
            Product product = request.product();
            if (!productIds.add(product.getId())) {
                throw new BusinessRuleException("A product can be transferred only once per operation");
            }
            boolean sourceFirst = source.getId().compareTo(destination.getId()) < 0;
            Optional<StockLevel> first =
                    levels.findByProductIdAndWarehouseId(
                            product.getId(), sourceFirst ? source.getId() : destination.getId());
            Optional<StockLevel> second =
                    levels.findByProductIdAndWarehouseId(
                            product.getId(), sourceFirst ? destination.getId() : source.getId());
            Optional<StockLevel> sourceResult = sourceFirst ? first : second;
            Optional<StockLevel> destinationResult = sourceFirst ? second : first;
            StockLevel sourceLevel = sourceResult.orElseThrow(() -> insufficientStock(product));
            if (sourceLevel.getQuantity().compareTo(request.quantity()) < 0) {
                throw insufficientStock(product);
            }
            sourceLevels.put(product.getId(), sourceLevel);
            destinationLevels.put(
                    product.getId(),
                    destinationResult.orElseGet(() -> new StockLevel(product, destination)));
        }
        for (StockRequest request : sorted) {
            Product product = request.product();
            BigDecimal quantity = request.quantity();
            BigDecimal sourceAfter = apply(sourceLevels.get(product.getId()), quantity.negate());
            BigDecimal destinationAfter = apply(destinationLevels.get(product.getId()), quantity);
            levels.save(sourceLevels.get(product.getId()));
            levels.save(destinationLevels.get(product.getId()));
            record(
                    product,
                    source,
                    MovementType.TRANSFER_OUT,
                    quantity.negate(),
                    sourceAfter,
                    reference,
                    notes,
                    actor);
            record(
                    product,
                    destination,
                    MovementType.TRANSFER_IN,
                    quantity,
                    destinationAfter,
                    reference,
                    notes,
                    actor);
        }
        log.info("Stock transfer completed sourceWarehouseId={} destinationWarehouseId={} lineCount={} reference={} actorId={}",
                source.getId(), destination.getId(), sorted.size(), reference, actor);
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
            case ADJUSTMENT, PURCHASE_RECEIPT, SALE, TRANSFER_OUT, TRANSFER_IN -> quantity;
        };
    }

    private void requireWholeQuantity(BigDecimal quantity) {
        if (quantity == null || quantity.stripTrailingZeros().scale() > 0) {
            throw new BusinessRuleException("Quantity must be a whole number");
        }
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
        events.publishEvent(new StockChangedEvent(product.getId(), product.getSku(), warehouse.getId(),
                warehouse.getName(), type, change, after, product.getReorderLevel()));
    }

    private BusinessRuleException insufficientStock(Product product) {
        return new BusinessRuleException("Insufficient stock for " + product.getSku());
    }
}
