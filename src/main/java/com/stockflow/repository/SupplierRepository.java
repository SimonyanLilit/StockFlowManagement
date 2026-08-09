package com.stockflow.repository;

import com.stockflow.entity.Supplier;
import java.util.List;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

/** Provides persistence operations for supplier data. */
public interface SupplierRepository extends JpaRepository<Supplier, Long> {
  boolean existsByCompanyNameIgnoreCase(String name);

  boolean existsByCompanyNameIgnoreCaseAndIdNot(String name, Long id);

  @Query(
      "select s from Supplier s where :query='' or lower(s.companyName) like"
          + " lower(concat('%',:query,'%')) or lower(coalesce(s.contactName,'')) like"
          + " lower(concat('%',:query,'%'))")
  Page<Supplier> search(@Param("query") String query, Pageable pageable);

  List<Supplier> findByActiveTrueOrderByCompanyNameAsc();
}
