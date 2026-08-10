package com.stockflow.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;

public record SalesReportResponse(LocalDate from, LocalDate to, long completedOrders, BigDecimal revenue, BigDecimal unitsSold) {}
