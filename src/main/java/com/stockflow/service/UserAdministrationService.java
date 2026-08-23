package com.stockflow.service;

import com.stockflow.domain.enums.RoleName;
import com.stockflow.dto.request.AdminCreateUserRequest;
import com.stockflow.dto.request.AdminUpdateUserRequest;
import com.stockflow.dto.response.UserResponse;
import com.stockflow.entity.Role;
import com.stockflow.entity.User;
import com.stockflow.exception.BusinessRuleException;
import com.stockflow.exception.ConflictException;
import com.stockflow.exception.ErrorCode;
import com.stockflow.exception.ResourceNotFoundException;
import com.stockflow.repository.RefreshTokenRepository;
import com.stockflow.repository.RoleRepository;
import com.stockflow.repository.UserRepository;

import java.time.Instant;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


@Service
public class UserAdministrationService {
    private final UserRepository users;
    private final RoleRepository roles;
    private final RefreshTokenRepository refreshTokens;
    private final PasswordEncoder passwordEncoder;

    public UserAdministrationService(
            UserRepository users,
            RoleRepository roles,
            RefreshTokenRepository refreshTokens,
            PasswordEncoder passwordEncoder) {
        this.users = users;
        this.roles = roles;
        this.refreshTokens = refreshTokens;
        this.passwordEncoder = passwordEncoder;
    }


    @Transactional(readOnly = true)
    public Page<UserResponse> list(String query, int page, int size) {
        if (page < 0 || size < 1 || size > 100)
            throw new BusinessRuleException("Page size must be between 1 and 100");
        return users
                .search(
                        query == null ? "" : query.trim(),
                        PageRequest.of(page, size, Sort.by("lastName", "firstName")))
                .map(UserResponse::from);
    }


    @Transactional
    public UserResponse create(AdminCreateUserRequest request) {
        String email = normalizeEmail(request.email());
        if (users.existsByEmailIgnoreCase(email))
            throw new ConflictException(
                    ErrorCode.USER_EMAIL_ALREADY_EXISTS, "A user with this email already exists");
        User user =
                new User(
                        clean(request.firstName()),
                        clean(request.lastName()),
                        email,
                        passwordEncoder.encode(request.password()));
        user.getRoles().addAll(resolveRoles(request.roles()));
        return UserResponse.from(users.save(user));
    }


    @Transactional
    public UserResponse update(Long id, Long actorId, AdminUpdateUserRequest request) {
        User user = requireUser(id);
        String email = normalizeEmail(request.email());
        users
                .findByEmailIgnoreCase(email)
                .filter(found -> !found.getId().equals(id))
                .ifPresent(
                        found -> {
                            throw new ConflictException(
                                    ErrorCode.USER_EMAIL_ALREADY_EXISTS, "A user with this email already exists");
                        });
        Set<Role> replacementRoles = resolveRoles(request.roles());
        boolean willBeAdmin =
                replacementRoles.stream().anyMatch(role -> role.getName() == RoleName.ADMIN);
        boolean protectedChange =
                user.isEnabled() && isAdmin(user) && (!request.enabled() || !willBeAdmin);
        if (id.equals(actorId) && (!request.enabled() || !willBeAdmin))
            throw new BusinessRuleException(
                    "You cannot disable your own account or remove your own administrator role");
        if (protectedChange && users.countEnabledAdministrators() <= 1)
            throw new BusinessRuleException("At least one enabled administrator is required");

        user.setFirstName(clean(request.firstName()));
        user.setLastName(clean(request.lastName()));
        user.setEmail(email);
        user.setEnabled(request.enabled());
        user.getRoles().clear();
        user.getRoles().addAll(replacementRoles);
        if (!request.enabled()) refreshTokens.revokeAllForUser(id, Instant.now());
        return UserResponse.from(user);
    }

    /**
     * Resets the user's password and revokes active sessions.
     */
    @Transactional
    public void resetPassword(Long id, String password) {
        User user = requireUser(id);
        user.setPasswordHash(passwordEncoder.encode(password));
        refreshTokens.revokeAllForUser(id, Instant.now());
    }


    public RoleName[] roleNames() {
        return RoleName.values();
    }

    private User requireUser(Long id) {
        return users
                .findById(id)
                .orElseThrow(
                        () -> new ResourceNotFoundException(ErrorCode.USER_NOT_FOUND, "User not found"));
    }

    private Set<Role> resolveRoles(Set<RoleName> names) {
        return names.stream()
                .map(
                        name ->
                                roles
                                        .findByName(name)
                                        .orElseThrow(
                                                () ->
                                                        new ResourceNotFoundException(
                                                                ErrorCode.ROLE_NOT_FOUND, "Role not found: " + name)))
                .collect(Collectors.toSet());
    }

    private boolean isAdmin(User user) {
        return user.getRoles().stream().anyMatch(role -> role.getName() == RoleName.ADMIN);
    }

    private String clean(String value) {
        return value.trim();
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
