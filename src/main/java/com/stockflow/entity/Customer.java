package com.stockflow.entity;

import jakarta.persistence.*;
import java.time.Instant;
import org.hibernate.envers.Audited;

/** Represents the persisted customer domain model. */
@Entity
@Table(name = "customers")
@Audited
public class Customer {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "customer_number", nullable = false, unique = true, length = 30)
  private String customerNumber;

  @Column(name = "company_name", nullable = false, unique = true, length = 180)
  private String companyName;

  @Column(name = "contact_name", length = 180)
  private String contactName;

  @Column(length = 255)
  private String email;

  @Column(length = 50)
  private String phone;

  @Column(length = 500)
  private String address;

  @Column(nullable = false)
  private boolean active = true;

  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;

  protected Customer() {}

  public Customer(
      String number, String company, String contact, String email, String phone, String address) {
    customerNumber = number;
    update(company, contact, email, phone, address, true);
  }

  /** Updates the identified record after validation. */
  public void update(
      String company, String contact, String email, String phone, String address, boolean active) {
    companyName = company;
    contactName = contact;
    this.email = email;
    this.phone = phone;
    this.address = address;
    this.active = active;
  }

  @PrePersist
  void create() {
    createdAt = updatedAt = Instant.now();
  }

  @PreUpdate
  void touch() {
    updatedAt = Instant.now();
  }

  public Long getId() {
    return id;
  }

  public String getCustomerNumber() {
    return customerNumber;
  }

  public String getCompanyName() {
    return companyName;
  }

  public String getContactName() {
    return contactName;
  }

  public String getEmail() {
    return email;
  }

  public String getPhone() {
    return phone;
  }

  public String getAddress() {
    return address;
  }

  public boolean isActive() {
    return active;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }

  public Instant getUpdatedAt() {
    return updatedAt;
  }
}
