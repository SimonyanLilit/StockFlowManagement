package com.stockflow.repository;

import com.stockflow.entity.PasswordCodePurpose;
import com.stockflow.entity.PasswordVerificationCode;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface PasswordVerificationCodeRepository extends JpaRepository<PasswordVerificationCode, UUID> {
    Optional<PasswordVerificationCode> findFirstByUserIdAndPurposeOrderByCreatedAtDesc(Long userId, PasswordCodePurpose purpose);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<PasswordVerificationCode> findFirstByUserIdAndPurposeAndConsumedAtIsNullOrderByCreatedAtDesc(
            Long userId, PasswordCodePurpose purpose);

    @Modifying
    @Query("update PasswordVerificationCode code set code.consumedAt = :now where code.user.id = :userId and code.purpose = :purpose and code.consumedAt is null")
    int consumeActive(@Param("userId") Long userId, @Param("purpose") PasswordCodePurpose purpose, @Param("now") Instant now);
}
