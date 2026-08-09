package com.stockflow.dto.response;

import com.stockflow.entity.Supplier;
import java.time.Instant;

/** Represents supplier data returned by the API. */
public record SupplierResponse(
    Long id,
    String companyName,
    String contactName,
    String email,
    String phone,
    String address,
    boolean active,
    Instant createdAt,
    Instant updatedAt) {
  /** Maps a supplier entity to its API representation. */
  public static SupplierResponse from(Supplier s) {
    return new SupplierResponse(
        s.getId(),
        s.getCompanyName(),
        s.getContactName(),
        s.getEmail(),
        s.getPhone(),
        s.getAddress(),
        s.isActive(),
        s.getCreatedAt(),
        s.getUpdatedAt());
  }
}
