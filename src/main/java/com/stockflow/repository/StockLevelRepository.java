package com.stockflow.repository;

import com.stockflow.entity.StockLevel;
import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
public interface StockLevelRepository extends JpaRepository<StockLevel, Long> {
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  Optional<StockLevel> findByProductIdAndWarehouseId(Long productId, Long warehouseId);

  @Query("select coalesce(sum(s.quantity),0) from StockLevel s where s.product.id=:id")
  BigDecimal totalForProduct(@Param("id") Long productId);

  @Query(
      "select s.product.id, coalesce(sum(s.quantity), 0) from StockLevel s "
          + "where s.product.id in :productIds group by s.product.id")
  List<Object[]> totalsForProducts(@Param("productIds") Collection<Long> productIds);
}
