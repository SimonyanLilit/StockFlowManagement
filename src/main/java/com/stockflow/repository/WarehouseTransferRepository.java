package com.stockflow.repository;

import com.stockflow.domain.enums.WarehouseTransferStatus;
import com.stockflow.entity.WarehouseTransfer;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

public interface WarehouseTransferRepository extends JpaRepository<WarehouseTransfer, Long> {
  @Query(value = "select nextval('warehouse_transfer_number_seq')", nativeQuery = true)
  Long nextTransferNumber();

  @Query("select distinct t from WarehouseTransfer t join fetch t.sourceWarehouse join fetch t.destinationWarehouse where (:status is null or t.status=:status) and (:query='' or lower(t.transferNumber) like lower(concat('%',:query,'%')) or lower(t.sourceWarehouse.name) like lower(concat('%',:query,'%')) or lower(t.destinationWarehouse.name) like lower(concat('%',:query,'%')))")
  Page<WarehouseTransfer> search(@Param("query") String query, @Param("status") WarehouseTransferStatus status, Pageable pageable);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select distinct t from WarehouseTransfer t left join fetch t.items where t.id=:id")
  Optional<WarehouseTransfer> findByIdForUpdate(@Param("id") Long id);
}
