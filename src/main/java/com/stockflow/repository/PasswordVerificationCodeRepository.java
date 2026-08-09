package com.stockflow.repository;

import com.stockflow.domain.enums.PasswordCodePurpose;
import com.stockflow.entity.PasswordVerificationCode;
import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

/** Provides persistence operations for password verification code data. */
public interface PasswordVerificationCodeRepository
    extends JpaRepository<PasswordVerificationCode, UUID> {
  Optional<PasswordVerificationCode> findFirstByUserIdAndPurposeOrderByCreatedAtDesc(
      Long userId, PasswordCodePurpose purpose);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  Optional<PasswordVerificationCode>
      findFirstByUserIdAndPurposeAndConsumedAtIsNullOrderByCreatedAtDesc(
          Long userId, PasswordCodePurpose purpose);

  @Modifying
  @Query(
      "update PasswordVerificationCode code set code.consumedAt = :now where code.user.id = :userId"
          + " and code.purpose = :purpose and code.consumedAt is null")
  int consumeActive(
      @Param("userId") Long userId,
      @Param("purpose") PasswordCodePurpose purpose,
      @Param("now") Instant now);
}
