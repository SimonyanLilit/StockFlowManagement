package com.stockflow.service;

import com.stockflow.dto.request.ChangePasswordRequest;
import com.stockflow.dto.request.LoginRequest;
import com.stockflow.dto.response.AuthResponse;
import com.stockflow.dto.response.UserResponse;
import com.stockflow.entity.RefreshToken;
import com.stockflow.entity.User;
import com.stockflow.exception.InvalidRefreshTokenException;
import com.stockflow.repository.RefreshTokenRepository;
import com.stockflow.repository.UserRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Locale;

@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;

    public AuthService(
            AuthenticationManager authenticationManager,
            UserRepository userRepository,
            RefreshTokenRepository refreshTokenRepository,
            PasswordEncoder passwordEncoder,
            TokenService tokenService
    ) {
        this.authenticationManager = authenticationManager;
        this.userRepository = userRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.tokenService = tokenService;
    }

    @Transactional
    public AuthResponse login(LoginRequest request) {
        String email = normalizeEmail(request.email());
        authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(email, request.password()));
        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new EntityNotFoundException("User not found"));
        return createSession(user);
    }

    @Transactional
    public AuthResponse refresh(String rawToken) {
        RefreshToken current = refreshTokenRepository.findActive(tokenService.hash(rawToken), Instant.now())
                .orElseThrow(InvalidRefreshTokenException::new);

        TokenService.RawRefreshToken replacement = tokenService.createRefreshToken();
        current.revoke(replacement.hash());
        refreshTokenRepository.save(new RefreshToken(current.getUser(), replacement.hash(), replacement.expiresAt()));

        return response(current.getUser(), tokenService.createAccessToken(current.getUser()), replacement.raw());
    }

    @Transactional
    public void logout(String rawToken) {
        refreshTokenRepository.findActive(tokenService.hash(rawToken), Instant.now())
                .ifPresent(token -> token.revoke(null));
    }

    @Transactional
    public void changePassword(Long userId, ChangePasswordRequest request) {
        User user = requireUser(userId);
        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new IllegalArgumentException("Current password is incorrect");
        }
        if (passwordEncoder.matches(request.newPassword(), user.getPasswordHash())) {
            throw new IllegalArgumentException("New password must be different from the current password");
        }
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        refreshTokenRepository.revokeAllForUser(userId, Instant.now());
    }

    @Transactional(readOnly = true)
    public UserResponse me(Long userId) {
        return UserResponse.from(requireUser(userId));
    }

    private AuthResponse createSession(User user) {
        TokenService.RawRefreshToken refreshToken = tokenService.createRefreshToken();
        refreshTokenRepository.save(new RefreshToken(user, refreshToken.hash(), refreshToken.expiresAt()));
        return response(user, tokenService.createAccessToken(user), refreshToken.raw());
    }

    private AuthResponse response(User user, String accessToken, String rawRefreshToken) {
        return new AuthResponse(accessToken, rawRefreshToken, "Bearer",
                tokenService.accessTokenExpiresInSeconds(), UserResponse.from(user));
    }

    private User requireUser(Long id) {
        return userRepository.findById(id).filter(User::isEnabled)
                .orElseThrow(() -> new EntityNotFoundException("User not found"));
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
