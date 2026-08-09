package com.stockflow.repository;

import com.stockflow.entity.Customer;
import java.util.List;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

/** Provides persistence operations for customer data. */
public interface CustomerRepository extends JpaRepository<Customer, Long> {
  @Query(
      "select c from Customer c where :query='' or lower(c.companyName) like"
          + " lower(concat('%',:query,'%')) or lower(c.customerNumber) like"
          + " lower(concat('%',:query,'%')) or lower(coalesce(c.contactName,'')) like"
          + " lower(concat('%',:query,'%'))")
  Page<Customer> search(@Param("query") String query, Pageable pageable);

  List<Customer> findByActiveTrueOrderByCompanyNameAsc();

  boolean existsByCompanyNameIgnoreCase(String name);

  boolean existsByCompanyNameIgnoreCaseAndIdNot(String name, Long id);

  @Query(value = "select nextval('customer_number_seq')", nativeQuery = true)
  Long nextCustomerNumber();
}
