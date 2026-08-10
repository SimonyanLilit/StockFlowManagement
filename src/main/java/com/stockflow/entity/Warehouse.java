package com.stockflow.entity;

import jakarta.persistence.*;
import java.time.Instant;
import org.hibernate.envers.Audited;

/** Represents the persisted warehouse domain model. */
@Entity
@Table(name = "warehouses")
@Audited
public class Warehouse {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false, unique = true, length = 30)
  private String code;

  @Column(nullable = false, length = 120)
  private String name;

  @Column(length = 255)
  private String location;

  @Column(nullable = false)
  private boolean active = true;

  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;

  protected Warehouse() {}

  public Warehouse(String code, String name, String location) {
    this.code = code;
    this.name = name;
    this.location = location;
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

  public String getCode() {
    return code;
  }

  public String getName() {
    return name;
  }

  public String getLocation() {
    return location;
  }

  public boolean isActive() {
    return active;
  }

  public void update(String code, String name, String location, boolean active) {
    this.code = code;
    this.name = name;
    this.location = location;
    this.active = active;
  }
}
