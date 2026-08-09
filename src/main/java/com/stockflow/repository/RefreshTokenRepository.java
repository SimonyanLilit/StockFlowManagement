package com.stockflow.repository;

import com.stockflow.entity.RefreshToken;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Provides persistence operations for refresh token data. */
public interface RefreshTokenRepository extends JpaRepository<RefreshToken, UUID> {

  @Query(
      """
      select token from RefreshToken token
      join fetch token.user user
      where token.tokenHash = :hash
        and token.revokedAt is null
        and token.expiresAt > :now
        and user.enabled = true
      """)
  Optional<RefreshToken> findActive(@Param("hash") String hash, @Param("now") Instant now);

  @Modifying
  @Query(
      "update RefreshToken token set token.revokedAt = :now where token.user.id = :userId and"
          + " token.revokedAt is null")
  int revokeAllForUser(@Param("userId") Long userId, @Param("now") Instant now);
}
