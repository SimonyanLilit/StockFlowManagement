package com.stockflow.service;

import com.stockflow.entity.User;
import com.stockflow.service.port.TokenProvider;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

/**
 * Coordinates token business operations and transactional rules.
 */
@Service
public class TokenService implements TokenProvider {

    private final JwtEncoder jwtEncoder;
    private final String issuer;
    private final Duration accessTokenTtl;
    private final Duration refreshTokenTtl;
    private final SecureRandom secureRandom = new SecureRandom();

    public TokenService(
            JwtEncoder jwtEncoder,
            @Value("${stockflow.security.jwt.issuer}") String issuer,
            @Value("${stockflow.security.jwt.access-token-ttl}") Duration accessTokenTtl,
            @Value("${stockflow.security.jwt.refresh-token-ttl}") Duration refreshTokenTtl) {
        this.jwtEncoder = jwtEncoder;
        this.issuer = issuer;
        this.accessTokenTtl = accessTokenTtl;
        this.refreshTokenTtl = refreshTokenTtl;
    }

    /**
     * Creates a signed short-lived access token for the user.
     *
     * @param user user used by the operation
     * @return result produced by the operation
     */
    @Override
    public String createAccessToken(User user) {
        Instant now = Instant.now();
        JwtClaimsSet claims =
                JwtClaimsSet.builder()
                        .issuer(issuer)
                        .issuedAt(now)
                        .expiresAt(now.plus(accessTokenTtl))
                        .subject(user.getId().toString())
                        .claim(
                                "roles",
                                user.getRoles().stream().map(role -> role.getName().name()).sorted().toList())
                        .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }

    /**
     * Creates a cryptographically secure refresh-token value and hash.
     *
     * @return result produced by the operation
     */
    @Override
    public RefreshTokenValue createRefreshToken() {
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);
        String raw = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        return new RefreshTokenValue(raw, hash(raw), Instant.now().plus(refreshTokenTtl));
    }

    /**
     * Returns the stable SHA-256 hash used to persist a token safely.
     *
     * @param rawToken raw token used by the operation
     * @return result produced by the operation
     */
    @Override
    public String hash(String rawToken) {
        try {
            byte[] digest =
                    MessageDigest.getInstance("SHA-256").digest(rawToken.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is not available", exception);
        }
    }

    /**
     * Returns the configured access-token lifetime in seconds.
     *
     * @return result produced by the operation
     */
    @Override
    public long accessTokenExpiresInSeconds() {
        return accessTokenTtl.toSeconds();
    }
}
