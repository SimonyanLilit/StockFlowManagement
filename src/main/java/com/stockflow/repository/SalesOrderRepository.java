package com.stockflow.repository;

import com.stockflow.domain.enums.SalesOrderStatus;
import com.stockflow.entity.*;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

/** Provides persistence operations for sales order data. */
public interface SalesOrderRepository extends JpaRepository<SalesOrder, Long> {
  @Query(value = "select nextval('sales_order_number_seq')", nativeQuery = true)
  Long nextOrderNumber();

  @Query(
      "select distinct so from SalesOrder so join fetch so.customer join fetch so.warehouse where"
          + " (:status is null or so.status=:status) and (:query='' or lower(so.orderNumber) like"
          + " lower(concat('%',:query,'%')) or lower(so.customer.companyName) like"
          + " lower(concat('%',:query,'%')))")
  Page<SalesOrder> search(
      @Param("query") String query, @Param("status") SalesOrderStatus status, Pageable pageable);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select distinct so from SalesOrder so left join fetch so.items where so.id=:id")
  Optional<SalesOrder> findByIdForUpdate(@Param("id") Long id);
}
