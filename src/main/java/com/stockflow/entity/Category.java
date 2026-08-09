package com.stockflow.entity;

import jakarta.persistence.*;
import java.time.Instant;
import org.hibernate.envers.Audited;

/** Represents the persisted category domain model. */
@Entity
@Table(name = "categories")
@Audited
public class Category {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false, unique = true, length = 120)
  private String name;

  @Column(length = 500)
  private String description;

  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;

  protected Category() {}

  public Category(String name, String description) {
    this.name = name;
    this.description = description;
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

  public String getName() {
    return name;
  }

  public String getDescription() {
    return description;
  }

  /** Updates the identified record after validation. */
  public void update(String name, String description) {
    this.name = name;
    this.description = description;
  }
}
