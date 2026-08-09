package com.stockflow.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.HashSet;
import java.util.Set;
import org.hibernate.envers.Audited;

/** Represents the persisted request map domain model. */
@Entity
@Table(name = "request_maps")
@Audited
public class RequestMap {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false, unique = true, length = 120)
  private String name;

  @Column(name = "path_pattern", nullable = false, length = 255)
  private String pathPattern;

  @Column(name = "http_method", length = 10)
  private String httpMethod;

  @Column(nullable = false)
  private int priority = 100;

  @Column(nullable = false)
  private boolean enabled = true;

  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;

  @ManyToMany(fetch = FetchType.EAGER)
  @JoinTable(
      name = "request_map_roles",
      joinColumns = @JoinColumn(name = "request_map_id"),
      inverseJoinColumns = @JoinColumn(name = "role_id"))
  private Set<Role> roles = new HashSet<>();

  protected RequestMap() {}

  public RequestMap(
      String name, String pathPattern, String httpMethod, int priority, boolean enabled) {
    update(name, pathPattern, httpMethod, priority, enabled);
  }

  @PrePersist
  void createTimestamps() {
    Instant now = Instant.now();
    createdAt = now;
    updatedAt = now;
  }

  @PreUpdate
  void updateTimestamp() {
    updatedAt = Instant.now();
  }

  /** Updates the identified record after validation. */
  public void update(
      String name, String pathPattern, String httpMethod, int priority, boolean enabled) {
    this.name = name;
    this.pathPattern = pathPattern;
    this.httpMethod = httpMethod;
    this.priority = priority;
    this.enabled = enabled;
  }

  public Long getId() {
    return id;
  }

  public String getName() {
    return name;
  }

  public String getPathPattern() {
    return pathPattern;
  }

  public String getHttpMethod() {
    return httpMethod;
  }

  public int getPriority() {
    return priority;
  }

  public boolean isEnabled() {
    return enabled;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }

  public Instant getUpdatedAt() {
    return updatedAt;
  }

  public Set<Role> getRoles() {
    return roles;
  }
}
