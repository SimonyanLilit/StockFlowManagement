package com.stockflow.service.port;

import com.stockflow.entity.User;
import java.time.Instant;

/** Provides access-token and refresh-token operations to authentication workflows. */
public interface TokenProvider {

  /** Creates a signed access token for the supplied user. */
  String createAccessToken(User user);

  /** Creates a new opaque refresh token and its persistence-safe hash. */
  RefreshTokenValue createRefreshToken();

  /** Returns a stable, one-way hash of sensitive token material. */
  String hash(String rawToken);

  /** Returns the access-token lifetime in seconds. */
  long accessTokenExpiresInSeconds();

  /** Carries a refresh token only while an authentication workflow is executing. */
  record RefreshTokenValue(String raw, String hash, Instant expiresAt) {}
}
