package com.stockflow.dto.response;

/** Represents inventory summary data returned by the API. */
public record InventorySummaryResponse(long products, long lowStock, long warehouses) {}
