package com.stockflow.repository;

import com.stockflow.domain.enums.PurchaseOrderStatus;
import com.stockflow.entity.*;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

/** Provides persistence operations for purchase order data. */
public interface PurchaseOrderRepository extends JpaRepository<PurchaseOrder, Long> {
  @Query(value = "select nextval('purchase_order_number_seq')", nativeQuery = true)
  Long nextOrderNumber();

  @Query(
      "select distinct po from PurchaseOrder po join fetch po.supplier join fetch po.warehouse"
          + " where (:status is null or po.status=:status) and (:query='' or lower(po.orderNumber)"
          + " like lower(concat('%',:query,'%')) or lower(po.supplier.companyName) like"
          + " lower(concat('%',:query,'%')))")
  Page<PurchaseOrder> search(
      @Param("query") String query, @Param("status") PurchaseOrderStatus status, Pageable pageable);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select distinct po from PurchaseOrder po left join fetch po.items where po.id=:id")
  Optional<PurchaseOrder> findByIdForUpdate(@Param("id") Long id);
}
