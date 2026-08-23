package com.stockflow.controller;

import com.stockflow.dto.request.ChangePasswordRequest;
import com.stockflow.dto.request.ConfirmForgotPasswordRequest;
import com.stockflow.dto.request.ConfirmPasswordChangeRequest;
import com.stockflow.dto.request.ForgotPasswordRequest;
import com.stockflow.dto.request.LoginRequest;
import com.stockflow.dto.request.LogoutRequest;
import com.stockflow.dto.request.RefreshRequest;
import com.stockflow.dto.response.AuthResponse;
import com.stockflow.dto.response.UserResponse;
import com.stockflow.service.AuthService;
import com.stockflow.service.PasswordVerificationService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;


@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Authentication")
public class AuthController {

    private final AuthService authService;
    private final PasswordVerificationService passwordVerificationService;

    public AuthController(
            AuthService authService, PasswordVerificationService passwordVerificationService) {
        this.authService = authService;
        this.passwordVerificationService = passwordVerificationService;
    }

    /**
     * Authenticates credentials and returns a new token pair.
     */
    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    /**
     * Rotates a valid refresh token and returns a new token pair.
     */
    @PostMapping("/refresh")
    public AuthResponse refresh(@Valid @RequestBody RefreshRequest request) {
        return authService.refresh(request.refreshToken());
    }

    /**
     * Revokes the supplied refresh token.
     */
    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(@Valid @RequestBody LogoutRequest request) {
        authService.logout(request.refreshToken());
    }

    /**
     * Changes the authenticated user's password and revokes active sessions.
     */
    @PostMapping("/change-password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changePassword(
            JwtAuthenticationToken authentication, @Valid @RequestBody ChangePasswordRequest request) {
        Long userId = Long.parseLong(authentication.getName());
        authService.changePassword(userId, request);
    }

    /**
     * Sends a verification code for an authenticated password change.
     */
    @PostMapping("/password-change/code")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void requestPasswordChangeCode(JwtAuthenticationToken authentication) {
        passwordVerificationService.requestAuthenticatedChange(
                Long.parseLong(authentication.getName()));
    }

    /**
     * Verifies the code and completes an authenticated password change.
     */
    @PostMapping("/password-change/confirm")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void confirmPasswordChange(
            JwtAuthenticationToken authentication,
            @Valid @RequestBody ConfirmPasswordChangeRequest request) {
        passwordVerificationService.confirmAuthenticatedChange(
                Long.parseLong(authentication.getName()), request.code(), request.newPassword());
    }

    /**
     * Starts password recovery without revealing whether the account exists.
     */
    @PostMapping("/forgot-password")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public void forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        passwordVerificationService.requestForgotPassword(request.email());
    }

    /**
     * Validates the recovery code and resets the account password.
     */
    @PostMapping("/forgot-password/confirm")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void confirmForgotPassword(@Valid @RequestBody ConfirmForgotPasswordRequest request) {
        passwordVerificationService.confirmForgotPassword(
                request.email(), request.code(), request.newPassword());
    }


    @GetMapping("/me")
    public UserResponse me(JwtAuthenticationToken authentication) {
        return authService.me(Long.parseLong(authentication.getName()));
    }
}
