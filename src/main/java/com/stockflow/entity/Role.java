package com.stockflow.entity;

import com.stockflow.domain.enums.RoleName;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.envers.Audited;

/** Represents the persisted role domain model. */
@Entity
@Table(name = "roles")
@Audited
public class Role {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, unique = true, length = 50)
  private RoleName name;

  protected Role() {}

  public Long getId() {
    return id;
  }

  public RoleName getName() {
    return name;
  }
}
