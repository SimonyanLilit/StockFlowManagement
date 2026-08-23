package com.stockflow.dto.response;

import com.stockflow.entity.Customer;
import java.time.Instant;

/** Represents customer data returned by the API. */
public record CustomerResponse(
    Long id,
    String customerNumber,
    String companyName,
    String contactName,
    String email,
    String phone,
    String address,
    boolean active,
    Instant createdAt,
    Instant updatedAt) {

  public static CustomerResponse from(Customer c) {
    return new CustomerResponse(
        c.getId(),
        c.getCustomerNumber(),
        c.getCompanyName(),
        c.getContactName(),
        c.getEmail(),
        c.getPhone(),
        c.getAddress(),
        c.isActive(),
        c.getCreatedAt(),
        c.getUpdatedAt());
  }
}
