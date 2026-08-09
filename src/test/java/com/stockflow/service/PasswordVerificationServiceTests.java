package com.stockflow.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.stockflow.domain.enums.PasswordCodePurpose;
import com.stockflow.entity.*;
import com.stockflow.repository.*;
import com.stockflow.service.port.PasswordCodeSender;
import com.stockflow.service.port.TokenProvider;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

class PasswordVerificationServiceTests {
  private final UserRepository users = mock(UserRepository.class);
  private final PasswordVerificationCodeRepository codes =
      mock(PasswordVerificationCodeRepository.class);
  private final RefreshTokenRepository refreshTokens = mock(RefreshTokenRepository.class);
  private final PasswordEncoder encoder = mock(PasswordEncoder.class);
  private final TokenProvider tokenProvider = mock(TokenProvider.class);
  private final PasswordCodeSender codeSender = mock(PasswordCodeSender.class);
  private final PasswordVerificationService service =
      new PasswordVerificationService(
          users,
          codes,
          refreshTokens,
          encoder,
          tokenProvider,
          codeSender,
          Duration.ofMinutes(10),
          Duration.ofMinutes(1),
          5);

  @Test
  void requestCreatesHashedCodeAndSendsEmail() {
    User user = user();
    when(users.findById(4L)).thenReturn(Optional.of(user));
    when(codes.findFirstByUserIdAndPurposeOrderByCreatedAtDesc(
            4L, PasswordCodePurpose.PASSWORD_CHANGE))
        .thenReturn(Optional.empty());
    when(tokenProvider.hash(anyString())).thenReturn("hashed-code");

    service.requestAuthenticatedChange(4L);

    verify(codes)
        .consumeActive(eq(4L), eq(PasswordCodePurpose.PASSWORD_CHANGE), any(Instant.class));
    verify(codes)
        .save(
            argThat(
                code ->
                    code.getCodeHash().equals("hashed-code")
                        && code.getExpiresAt().isAfter(Instant.now())));
    verify(codeSender)
        .sendPasswordCode(
            eq(user), eq(PasswordCodePurpose.PASSWORD_CHANGE), matches("\\d{6}"), eq(10L));
  }

  @Test
  void validCodeChangesPasswordAndRevokesRefreshTokens() {
    User user = user();
    PasswordVerificationCode code =
        new PasswordVerificationCode(
            user, PasswordCodePurpose.PASSWORD_CHANGE, "expected", Instant.now().plusSeconds(300));
    when(users.findById(4L)).thenReturn(Optional.of(user));
    when(codes.findFirstByUserIdAndPurposeAndConsumedAtIsNullOrderByCreatedAtDesc(
            4L, PasswordCodePurpose.PASSWORD_CHANGE))
        .thenReturn(Optional.of(code));
    when(tokenProvider.hash("4:PASSWORD_CHANGE:123456")).thenReturn("expected");
    when(encoder.matches("Replacement123!", "old-hash")).thenReturn(false);
    when(encoder.encode("Replacement123!")).thenReturn("new-hash");

    service.confirmAuthenticatedChange(4L, "123456", "Replacement123!");

    assertNotNull(code.getConsumedAt());
    assertEquals("new-hash", user.getPasswordHash());
    verify(refreshTokens).revokeAllForUser(eq(4L), any(Instant.class));
  }

  @Test
  void invalidCodeRecordsAnAttemptWithoutChangingPassword() {
    User user = user();
    PasswordVerificationCode code =
        new PasswordVerificationCode(
            user, PasswordCodePurpose.PASSWORD_CHANGE, "expected", Instant.now().plusSeconds(300));
    when(users.findById(4L)).thenReturn(Optional.of(user));
    when(codes.findFirstByUserIdAndPurposeAndConsumedAtIsNullOrderByCreatedAtDesc(
            4L, PasswordCodePurpose.PASSWORD_CHANGE))
        .thenReturn(Optional.of(code));
    when(tokenProvider.hash(anyString())).thenReturn("wrong");

    assertThrows(
        IllegalArgumentException.class,
        () -> service.confirmAuthenticatedChange(4L, "000000", "Replacement123!"));
    assertEquals(1, code.getAttempts());
    assertEquals("old-hash", user.getPasswordHash());
    verifyNoInteractions(refreshTokens);
  }

  @Test
  void forgotRequestDoesNotRevealMissingAccount() {
    when(users.findByEmailIgnoreCase("missing@example.com")).thenReturn(Optional.empty());
    assertDoesNotThrow(() -> service.requestForgotPassword(" Missing@Example.com "));
    verifyNoInteractions(codes, codeSender);
  }

  private User user() {
    User user = new User("Test", "User", "test@example.com", "old-hash");
    ReflectionTestUtils.setField(user, "id", 4L);
    return user;
  }
}
