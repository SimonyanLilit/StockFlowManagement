package com.stockflow.service;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import com.stockflow.entity.User;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

class TokenServiceTests {

    private static final String SECRET = "test-secret-that-is-at-least-32-bytes-long";

    @Test
    void createsSignedAccessTokenWithStableUserIdSubject() {
        SecretKey key = new SecretKeySpec(SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        TokenService service = new TokenService(
                new NimbusJwtEncoder(new ImmutableSecret<>(key)),
                "stockflow-test",
                Duration.ofMinutes(15),
                Duration.ofDays(7));
        User user = new User("Test", "Admin", "admin@example.com", "unused");
        ReflectionTestUtils.setField(user, "id", 42L);

        String encoded = service.createAccessToken(user);
        Jwt jwt = NimbusJwtDecoder.withSecretKey(key).build().decode(encoded);

        assertThat(jwt.getSubject()).isEqualTo("42");
        assertThat(jwt.getClaimAsString("iss")).isEqualTo("stockflow-test");
        assertThat(jwt.getClaimAsStringList("roles")).isEmpty();
    }

    @Test
    void createsUniqueOpaqueRefreshTokensAndOnlyStoresDeterministicHashes() {
        SecretKey key = new SecretKeySpec(SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        TokenService service = new TokenService(
                new NimbusJwtEncoder(new ImmutableSecret<>(key)),
                "stockflow-test",
                Duration.ofMinutes(15),
                Duration.ofDays(7));

        TokenService.RawRefreshToken first = service.createRefreshToken();
        TokenService.RawRefreshToken second = service.createRefreshToken();

        assertThat(first.raw()).isNotEqualTo(second.raw());
        assertThat(first.hash()).hasSize(64).isEqualTo(service.hash(first.raw()));
        assertThat(first.hash()).doesNotContain(first.raw());
    }
}
