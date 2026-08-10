package com.stockflow.dto.response;

import java.time.Instant;

/** A compact, display-ready operational event for the overview dashboard. */
public record DashboardActivityResponse(
    String type, String title, String detail, Instant occurredAt) {}
