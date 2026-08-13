package com.stockflow.controller;

import com.stockflow.dto.response.UserRevisionResponse;
import com.stockflow.service.TableAuditService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

import java.util.List;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 * Exposes HTTP endpoints for audit operations.
 */
@RestController
@RequestMapping("/api/v1/audit")
@Tag(name = "Audit")
@SecurityRequirement(name = "bearerAuth")
public class AuditController {
    private final TableAuditService auditService;

    public AuditController(TableAuditService auditService) {
        this.auditService = auditService;
    }

    /**
     * Returns recent audited revisions.
     *
     * @param limit maximum number of records to return
     * @return result produced by the operation
     */
    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public List<UserRevisionResponse> recent(@RequestParam(defaultValue = "50") int limit) {
        return auditService.userRevisions(limit);
    }
}
