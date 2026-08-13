package com.stockflow.service;

import com.stockflow.domain.enums.PasswordCodePurpose;
import com.stockflow.entity.*;
import com.stockflow.exception.BusinessRuleException;
import com.stockflow.exception.ErrorCode;
import com.stockflow.exception.ResourceNotFoundException;
import com.stockflow.repository.*;
import com.stockflow.service.port.PasswordCodeSender;
import com.stockflow.service.port.TokenProvider;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.*;
import java.util.Locale;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Coordinates password verification business operations and transactional rules.
 */
@Service
public class PasswordVerificationService {
    private final UserRepository users;
    private final PasswordVerificationCodeRepository codes;
    private final RefreshTokenRepository refreshTokens;
    private final PasswordEncoder passwordEncoder;
    private final TokenProvider tokenProvider;
    private final PasswordCodeSender codeSender;
    private final Duration ttl;
    private final Duration resendDelay;
    private final int maxAttempts;
    private final SecureRandom random = new SecureRandom();

    public PasswordVerificationService(
            UserRepository users,
            PasswordVerificationCodeRepository codes,
            RefreshTokenRepository refreshTokens,
            PasswordEncoder passwordEncoder,
            TokenProvider tokenProvider,
            PasswordCodeSender codeSender,
            @Value("${stockflow.security.password-code.ttl}") Duration ttl,
            @Value("${stockflow.security.password-code.resend-delay}") Duration resendDelay,
            @Value("${stockflow.security.password-code.max-attempts}") int maxAttempts) {
        this.users = users;
        this.codes = codes;
        this.refreshTokens = refreshTokens;
        this.passwordEncoder = passwordEncoder;
        this.tokenProvider = tokenProvider;
        this.codeSender = codeSender;
        this.ttl = ttl;
        this.resendDelay = resendDelay;
        this.maxAttempts = maxAttempts;
    }

    /**
     * Issues a verification code for an authenticated password change.
     *
     * @param userId user id used by the operation
     */
    @Transactional
    public void requestAuthenticatedChange(Long userId) {
        issue(requireEnabledUser(userId), PasswordCodePurpose.PASSWORD_CHANGE, false);
    }

    /**
     * Issues a recovery code without disclosing account existence.
     *
     * @param email email used by the operation
     */
    @Transactional
    public void requestForgotPassword(String email) {
        users
                .findByEmailIgnoreCase(normalizeEmail(email))
                .filter(User::isEnabled)
                .ifPresent(user -> issue(user, PasswordCodePurpose.PASSWORD_RESET, true));
    }

    /**
     * Validates the code and changes the authenticated user's password.
     *
     * @param userId      user id used by the operation
     * @param code        code used by the operation
     * @param newPassword new password used by the operation
     */
    @Transactional(noRollbackFor = IllegalArgumentException.class)
    public void confirmAuthenticatedChange(Long userId, String code, String newPassword) {
        changePassword(
                requireEnabledUser(userId), PasswordCodePurpose.PASSWORD_CHANGE, code, newPassword);
    }

    /**
     * Validates the recovery code and resets the account password.
     *
     * @param email       email used by the operation
     * @param code        code used by the operation
     * @param newPassword new password used by the operation
     */
    @Transactional(noRollbackFor = IllegalArgumentException.class)
    public void confirmForgotPassword(String email, String code, String newPassword) {
        User user =
                users
                        .findByEmailIgnoreCase(normalizeEmail(email))
                        .filter(User::isEnabled)
                        .orElseThrow(this::invalidCode);
        changePassword(user, PasswordCodePurpose.PASSWORD_RESET, code, newPassword);
    }

    private void issue(User user, PasswordCodePurpose purpose, boolean silentRateLimit) {
        Instant now = Instant.now();
        var latest = codes.findFirstByUserIdAndPurposeOrderByCreatedAtDesc(user.getId(), purpose);
        if (latest.isPresent() && latest.get().getCreatedAt().plus(resendDelay).isAfter(now)) {
            if (silentRateLimit) return;
            throw new BusinessRuleException("Please wait before requesting another code");
        }
        codes.consumeActive(user.getId(), purpose, now);
        String rawCode = "%06d".formatted(random.nextInt(1_000_000));
        codes.save(
                new PasswordVerificationCode(user, purpose, hash(user, purpose, rawCode), now.plus(ttl)));
        codeSender.sendPasswordCode(user, purpose, rawCode, Math.max(1, ttl.toMinutes()));
    }

    private void changePassword(
            User user, PasswordCodePurpose purpose, String rawCode, String newPassword) {
        PasswordVerificationCode code =
                codes
                        .findFirstByUserIdAndPurposeAndConsumedAtIsNullOrderByCreatedAtDesc(
                                user.getId(), purpose)
                        .orElseThrow(this::invalidCode);
        if (!code.isUsable(Instant.now(), maxAttempts)) throw invalidCode();
        if (!MessageDigest.isEqual(
                code.getCodeHash().getBytes(StandardCharsets.UTF_8),
                hash(user, purpose, rawCode).getBytes(StandardCharsets.UTF_8))) {
            code.recordFailedAttempt();
            throw invalidCode();
        }
        if (passwordEncoder.matches(newPassword, user.getPasswordHash()))
            throw new BusinessRuleException("New password must be different from the current password");
        code.consume();
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        refreshTokens.revokeAllForUser(user.getId(), Instant.now());
    }

    private String hash(User user, PasswordCodePurpose purpose, String rawCode) {
        return tokenProvider.hash(user.getId() + ":" + purpose + ":" + rawCode);
    }

    private User requireEnabledUser(Long id) {
        return users
                .findById(id)
                .filter(User::isEnabled)
                .orElseThrow(
                        () -> new ResourceNotFoundException(ErrorCode.USER_NOT_FOUND, "User not found"));
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private BusinessRuleException invalidCode() {
        return new BusinessRuleException("The verification code is invalid or expired");
    }
}
