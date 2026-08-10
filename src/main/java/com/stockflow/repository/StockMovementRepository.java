package com.stockflow.repository;

import com.stockflow.entity.StockMovement;
import com.stockflow.domain.enums.MovementType;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.JpaRepository;

/** Provides persistence operations for stock movement data. */
public interface StockMovementRepository extends JpaRepository<StockMovement, Long> {
  @Query("select m from StockMovement m join fetch m.product p join fetch m.warehouse w where "
      + "(:productId is null or p.id=:productId) and (:warehouseId is null or w.id=:warehouseId) "
      + "and (:type is null or m.movementType=:type) and (:query='' or lower(p.name) like lower(concat('%',:query,'%')) "
      + "or lower(p.sku) like lower(concat('%',:query,'%')) or lower(coalesce(m.reference,'')) like lower(concat('%',:query,'%')))")
  Page<StockMovement> search(@Param("query") String query, @Param("productId") Long productId,
      @Param("warehouseId") Long warehouseId, @Param("type") MovementType type, Pageable pageable);
}
