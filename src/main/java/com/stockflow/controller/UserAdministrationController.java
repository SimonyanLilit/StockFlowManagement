package com.stockflow.controller;

import com.stockflow.dto.request.AdminCreateUserRequest;
import com.stockflow.dto.request.AdminResetPasswordRequest;
import com.stockflow.dto.request.AdminUpdateUserRequest;
import com.stockflow.dto.response.UserResponse;
import com.stockflow.entity.RoleName;
import com.stockflow.service.UserAdministrationService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasRole('ADMIN')")
public class UserAdministrationController {
    private final UserAdministrationService service;

    public UserAdministrationController(UserAdministrationService service) { this.service = service; }

    @GetMapping("/users")
    public Page<UserResponse> users(@RequestParam(required = false) String q,
                                    @RequestParam(defaultValue = "0") int page,
                                    @RequestParam(defaultValue = "20") int size) {
        return service.list(q, page, size);
    }

    @PostMapping("/users")
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse create(@Valid @RequestBody AdminCreateUserRequest request) { return service.create(request); }

    @PutMapping("/users/{id}")
    public UserResponse update(@PathVariable Long id, @Valid @RequestBody AdminUpdateUserRequest request,
                               JwtAuthenticationToken authentication) {
        return service.update(id, Long.parseLong(authentication.getName()), request);
    }

    @PostMapping("/users/{id}/reset-password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void resetPassword(@PathVariable Long id, @Valid @RequestBody AdminResetPasswordRequest request) {
        service.resetPassword(id, request.password());
    }

    @GetMapping("/roles")
    public RoleName[] roles() { return service.roleNames(); }
}
