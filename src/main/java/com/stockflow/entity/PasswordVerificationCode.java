package com.stockflow.entity;

import com.stockflow.domain.enums.PasswordCodePurpose;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

/** Represents the persisted password verification code domain model. */
@Entity
@Table(name = "password_verification_codes")
public class PasswordVerificationCode {
  @Id private UUID id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "user_id", nullable = false)
  private User user;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 30)
  private PasswordCodePurpose purpose;

  @Column(name = "code_hash", nullable = false, length = 64)
  private String codeHash;

  @Column(nullable = false)
  private int attempts;

  @Column(name = "expires_at", nullable = false)
  private Instant expiresAt;

  @Column(name = "consumed_at")
  private Instant consumedAt;

  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;

  protected PasswordVerificationCode() {}

  public PasswordVerificationCode(
      User user, PasswordCodePurpose purpose, String codeHash, Instant expiresAt) {
    this.id = UUID.randomUUID();
    this.user = user;
    this.purpose = purpose;
    this.codeHash = codeHash;
    this.expiresAt = expiresAt;
  }

  @PrePersist
  void onCreate() {
    if (createdAt == null) createdAt = Instant.now();
  }

  public UUID getId() {
    return id;
  }

  public User getUser() {
    return user;
  }

  public PasswordCodePurpose getPurpose() {
    return purpose;
  }

  public String getCodeHash() {
    return codeHash;
  }

  public int getAttempts() {
    return attempts;
  }

  public Instant getExpiresAt() {
    return expiresAt;
  }

  public Instant getConsumedAt() {
    return consumedAt;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }

  /** Performs the record failed attempt operation. */
  public void recordFailedAttempt() {
    attempts++;
  }

  /** Performs the consume operation. */
  public void consume() {
    consumedAt = Instant.now();
  }

  public boolean isUsable(Instant now, int maxAttempts) {
    return consumedAt == null && expiresAt.isAfter(now) && attempts < maxAttempts;
  }
}
