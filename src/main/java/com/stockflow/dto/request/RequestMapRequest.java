package com.stockflow.dto.request;

import com.stockflow.entity.RoleName;
import jakarta.validation.constraints.*;
import java.util.Set;

public record RequestMapRequest(
        @NotBlank @Size(max = 120) String name,
        @NotBlank @Size(max = 255) @Pattern(regexp = "/api/.*", message = "must start with /api/") String pathPattern,
        @Pattern(regexp = "GET|POST|PUT|PATCH|DELETE", message = "must be a supported HTTP method") String httpMethod,
        @Min(0) @Max(10000) int priority,
        boolean enabled,
        @NotEmpty Set<RoleName> roles
) {}
