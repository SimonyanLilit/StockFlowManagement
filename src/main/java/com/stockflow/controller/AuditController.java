package com.stockflow.controller;

import com.stockflow.dto.response.UserRevisionResponse;
import com.stockflow.service.TableAuditService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/v1/audit")
public class AuditController {
    private final TableAuditService auditService;
    public AuditController(TableAuditService auditService) { this.auditService = auditService; }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public List<UserRevisionResponse> recent(@RequestParam(defaultValue = "50") int limit) {
        return auditService.userRevisions(limit);
    }
}
