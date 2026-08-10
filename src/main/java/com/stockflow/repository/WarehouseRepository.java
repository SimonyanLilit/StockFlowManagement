package com.stockflow.repository;

import com.stockflow.entity.Warehouse;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/** Provides persistence operations for warehouse data. */
public interface WarehouseRepository extends JpaRepository<Warehouse, Long> {
  boolean existsByCodeIgnoreCase(String code);

  List<Warehouse> findAllByActiveTrueOrderByNameAsc();
  List<Warehouse> findAllByOrderByNameAsc();
}
