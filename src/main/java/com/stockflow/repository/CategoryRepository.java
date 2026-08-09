package com.stockflow.repository;

import com.stockflow.entity.Category;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/** Provides persistence operations for category data. */
public interface CategoryRepository extends JpaRepository<Category, Long> {
  boolean existsByNameIgnoreCase(String name);

  List<Category> findAllByOrderByNameAsc();
}
