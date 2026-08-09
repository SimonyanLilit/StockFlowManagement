package com.stockflow.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.List;

/** Carries validated input for purchase receipt operations. */
public record PurchaseReceiptRequest(
    @NotEmpty List<@Valid PurchaseReceiptItemRequest> items, @Size(max = 500) String notes) {}
