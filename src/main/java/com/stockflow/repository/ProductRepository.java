package com.stockflow.repository;

import com.stockflow.entity.Product;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

/** Provides persistence operations for product data. */
public interface ProductRepository extends JpaRepository<Product, Long> {
  boolean existsBySkuIgnoreCase(String sku);

  boolean existsBySkuIgnoreCaseAndIdNot(String sku, Long id);

  @Query(
      "select p from Product p left join fetch p.category where lower(p.name) like"
          + " lower(concat('%',:q,'%')) or lower(p.sku) like lower(concat('%',:q,'%'))")
  Page<Product> search(@Param("q") String query, Pageable pageable);

  @EntityGraph(attributePaths = "category")
  Page<Product> findAll(Pageable pageable);

  @Query(
      value =
          "SELECT COUNT(*) FROM products p WHERE p.active = true AND COALESCE((SELECT"
              + " SUM(s.quantity) FROM stock_levels s WHERE s.product_id=p.id),0) <="
              + " p.reorder_level",
      nativeQuery = true)
  long countLowStock();
}
