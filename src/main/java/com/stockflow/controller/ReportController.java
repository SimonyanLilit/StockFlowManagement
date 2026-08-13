package com.stockflow.controller;

import com.stockflow.dto.response.*;
import com.stockflow.service.ReportService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/reports")
@Tag(name = "Operational reports")
@SecurityRequirement(name = "bearerAuth")
public class ReportController {
    private final ReportService service;

    public ReportController(ReportService service) {
        this.service = service;
    }

    @GetMapping("/dashboard")
    public OperationalDashboardResponse dashboard() {
        return service.dashboard();
    }

    @GetMapping("/dashboard/movements")
    public List<DashboardActivityResponse> recentMovements() {
        return service.recentMovements();
    }

    @GetMapping("/dashboard/activity")
    public List<DashboardActivityResponse> recentBusinessActivity() {
        return service.recentBusinessActivity();
    }

    @GetMapping("/inventory")
    public List<InventoryReportRow> inventory(@RequestParam(required = false) Long warehouseId, @RequestParam(defaultValue = "false") boolean lowStockOnly) {
        return service.inventory(warehouseId, lowStockOnly);
    }

    @GetMapping("/sales")
    public SalesReportResponse sales(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from, @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return service.sales(from, to);
    }

    @GetMapping("/movements")
    public List<MovementReportRow> movements(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from, @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return service.movements(from, to);
    }
}
