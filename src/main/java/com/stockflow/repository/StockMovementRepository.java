package com.stockflow.repository;

import com.stockflow.entity.StockMovement;
import org.springframework.data.jpa.repository.JpaRepository;

/** Provides persistence operations for stock movement data. */
public interface StockMovementRepository extends JpaRepository<StockMovement, Long> {}
