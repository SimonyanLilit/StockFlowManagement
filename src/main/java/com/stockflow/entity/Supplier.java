package com.stockflow.entity;

import jakarta.persistence.*;
import java.time.Instant;
import org.hibernate.envers.Audited;

/** Represents the persisted supplier domain model. */
@Entity
@Table(name = "suppliers")
@Audited
public class Supplier {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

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

  protected Supplier() {}

  public Supplier(
      String companyName, String contactName, String email, String phone, String address) {
    update(companyName, contactName, email, phone, address, true);
  }

  /** Updates the identified record after validation. */
  public void update(
      String companyName,
      String contactName,
      String email,
      String phone,
      String address,
      boolean active) {
    this.companyName = companyName;
    this.contactName = contactName;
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
  void updateTime() {
    updatedAt = Instant.now();
  }

  public Long getId() {
    return id;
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
