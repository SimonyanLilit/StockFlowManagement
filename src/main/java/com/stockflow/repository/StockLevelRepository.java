package com.stockflow.repository;

import com.stockflow.entity.StockLevel;
import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
import java.util.Optional;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

/** Provides persistence operations for stock level data. */
public interface StockLevelRepository extends JpaRepository<StockLevel, Long> {
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  Optional<StockLevel> findByProductIdAndWarehouseId(Long productId, Long warehouseId);

  @Query("select coalesce(sum(s.quantity),0) from StockLevel s where s.product.id=:id")
  BigDecimal totalForProduct(@Param("id") Long productId);
}
