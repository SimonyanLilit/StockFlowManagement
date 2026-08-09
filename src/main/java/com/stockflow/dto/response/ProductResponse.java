package com.stockflow.dto.response;

import com.stockflow.entity.Product;
import java.math.BigDecimal;
import java.time.Instant;

/** Represents product data returned by the API. */
public record ProductResponse(
    Long id,
    String sku,
    String name,
    String description,
    Long categoryId,
    String categoryName,
    String unit,
    BigDecimal unitPrice,
    BigDecimal reorderLevel,
    BigDecimal quantity,
    boolean lowStock,
    boolean active,
    Instant updatedAt) {
  /** Maps a product and its aggregate stock quantity to an API representation. */
  public static ProductResponse from(Product p, BigDecimal quantity) {
    return new ProductResponse(
        p.getId(),
        p.getSku(),
        p.getName(),
        p.getDescription(),
        p.getCategory() == null ? null : p.getCategory().getId(),
        p.getCategory() == null ? null : p.getCategory().getName(),
        p.getUnit(),
        p.getUnitPrice(),
        p.getReorderLevel(),
        quantity,
        quantity.compareTo(p.getReorderLevel()) <= 0,
        p.isActive(),
        p.getUpdatedAt());
  }
}
