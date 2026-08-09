package com.stockflow.dto.response;

/** Represents lookup data returned by the API. */
public record LookupResponse(Long id, String code, String name, String description) {}
