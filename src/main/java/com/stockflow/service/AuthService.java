package com.stockflow.service;

import com.stockflow.dto.request.ChangePasswordRequest;
import com.stockflow.dto.request.LoginRequest;
import com.stockflow.dto.response.AuthResponse;
import com.stockflow.dto.response.UserResponse;
import com.stockflow.entity.RefreshToken;
import com.stockflow.entity.User;
import com.stockflow.exception.BusinessRuleException;
import com.stockflow.exception.ErrorCode;
import com.stockflow.exception.InvalidRefreshTokenException;
import com.stockflow.exception.ResourceNotFoundException;
import com.stockflow.repository.RefreshTokenRepository;
import com.stockflow.repository.UserRepository;
import com.stockflow.service.port.TokenProvider;

import java.time.Instant;
import java.util.Locale;

import org.springframework.security.authentication.AuthenticationManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Coordinates auth business operations and transactional rules.
 */
@Service
public class AuthService {
    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final AuthenticationManager authenticationManager;
    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final TokenProvider tokenProvider;

    public AuthService(
            AuthenticationManager authenticationManager,
            UserRepository userRepository,
            RefreshTokenRepository refreshTokenRepository,
            PasswordEncoder passwordEncoder,
            TokenProvider tokenProvider) {
        this.authenticationManager = authenticationManager;
        this.userRepository = userRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.tokenProvider = tokenProvider;
    }

    /**
     * Authenticates credentials and returns a new token pair.
     *
     * @param request validated request payload
     * @return result produced by the operation
     */
    @Transactional
    public AuthResponse login(LoginRequest request) {
        String email = normalizeEmail(request.email());
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(email, request.password()));
        User user =
                userRepository
                        .findByEmailIgnoreCase(email)
                        .orElseThrow(
                                () -> new ResourceNotFoundException(ErrorCode.USER_NOT_FOUND, "User not found"));
        AuthResponse response = createSession(user);
        log.info("User login succeeded userId={}", user.getId());
        return response;
    }

    /**
     * Rotates a valid refresh token and returns a new token pair.
     *
     * @param rawToken raw token used by the operation
     * @return result produced by the operation
     */
    @Transactional
    public AuthResponse refresh(String rawToken) {
        RefreshToken current =
                refreshTokenRepository
                        .findActive(tokenProvider.hash(rawToken), Instant.now())
                        .orElseThrow(InvalidRefreshTokenException::new);

        TokenProvider.RefreshTokenValue replacement = tokenProvider.createRefreshToken();
        current.revoke(replacement.hash());
        refreshTokenRepository.save(
                new RefreshToken(current.getUser(), replacement.hash(), replacement.expiresAt()));
        log.debug("Refresh token rotated userId={}", current.getUser().getId());

        return response(
                current.getUser(), tokenProvider.createAccessToken(current.getUser()), replacement.raw());
    }

    /**
     * Revokes the supplied refresh token.
     *
     * @param rawToken raw token used by the operation
     */
    @Transactional
    public void logout(String rawToken) {
        refreshTokenRepository
                .findActive(tokenProvider.hash(rawToken), Instant.now())
                .ifPresent(token -> token.revoke(null));
        log.debug("Logout processed");
    }

    /**
     * Changes the authenticated user's password and revokes active sessions.
     *
     * @param userId  user id used by the operation
     * @param request validated request payload
     */
    @Transactional
    public void changePassword(Long userId, ChangePasswordRequest request) {
        User user = requireUser(userId);
        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new BusinessRuleException("Current password is incorrect");
        }
        if (passwordEncoder.matches(request.newPassword(), user.getPasswordHash())) {
            throw new BusinessRuleException("New password must be different from the current password");
        }
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        refreshTokenRepository.revokeAllForUser(userId, Instant.now());
        log.info("Password changed and sessions revoked userId={}", userId);
    }

    /**
     * Returns the authenticated user's current profile.
     *
     * @param userId user id used by the operation
     * @return result produced by the operation
     */
    @Transactional(readOnly = true)
    public UserResponse me(Long userId) {
        return UserResponse.from(requireUser(userId));
    }

    private AuthResponse createSession(User user) {
        TokenProvider.RefreshTokenValue refreshToken = tokenProvider.createRefreshToken();
        refreshTokenRepository.save(
                new RefreshToken(user, refreshToken.hash(), refreshToken.expiresAt()));
        return response(user, tokenProvider.createAccessToken(user), refreshToken.raw());
    }

    private AuthResponse response(User user, String accessToken, String rawRefreshToken) {
        return new AuthResponse(
                accessToken,
                rawRefreshToken,
                "Bearer",
                tokenProvider.accessTokenExpiresInSeconds(),
                UserResponse.from(user));
    }

    private User requireUser(Long id) {
        return userRepository
                .findById(id)
                .filter(User::isEnabled)
                .orElseThrow(
                        () -> new ResourceNotFoundException(ErrorCode.USER_NOT_FOUND, "User not found"));
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
