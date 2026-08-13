package com.stockflow.controller;

import com.stockflow.domain.enums.RoleName;
import com.stockflow.dto.request.AdminCreateUserRequest;
import com.stockflow.dto.request.AdminResetPasswordRequest;
import com.stockflow.dto.request.AdminUpdateUserRequest;
import com.stockflow.dto.response.UserResponse;
import com.stockflow.service.UserAdministrationService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.*;

/**
 * Exposes HTTP endpoints for user administration operations.
 */
@RestController
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Administration")
@SecurityRequirement(name = "bearerAuth")
public class UserAdministrationController {
    private final UserAdministrationService service;

    public UserAdministrationController(UserAdministrationService service) {
        this.service = service;
    }

    /**
     * Performs the users operation.
     *
     * @param q    optional text used to filter the results
     * @param page zero-based page index
     * @param size maximum number of records requested per page
     * @return result produced by the operation
     */
    @GetMapping("/users")
    public Page<UserResponse> users(
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return service.list(q, page, size);
    }

    /**
     * Creates a new record after validation.
     *
     * @param request validated request payload
     * @return result produced by the operation
     */
    @PostMapping("/users")
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse create(@Valid @RequestBody AdminCreateUserRequest request) {
        return service.create(request);
    }

    /**
     * Updates the identified record after validation.
     *
     * @param id             identifier of the requested record
     * @param request        validated request payload
     * @param authentication authentication used by the operation
     * @return result produced by the operation
     */
    @PutMapping("/users/{id}")
    public UserResponse update(
            @PathVariable Long id,
            @Valid @RequestBody AdminUpdateUserRequest request,
            JwtAuthenticationToken authentication) {
        return service.update(id, Long.parseLong(authentication.getName()), request);
    }

    /**
     * Resets the user's password and revokes active sessions.
     *
     * @param id      identifier of the requested record
     * @param request validated request payload
     */
    @PostMapping("/users/{id}/reset-password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void resetPassword(
            @PathVariable Long id, @Valid @RequestBody AdminResetPasswordRequest request) {
        service.resetPassword(id, request.password());
    }

    /**
     * Returns the supported application roles.
     *
     * @return result produced by the operation
     */
    @GetMapping("/roles")
    public RoleName[] roles() {
        return service.roleNames();
    }
}
