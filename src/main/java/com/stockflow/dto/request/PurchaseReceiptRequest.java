package com.stockflow.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.List;


public record PurchaseReceiptRequest(
    @NotEmpty List<@Valid PurchaseReceiptItemRequest> items, @Size(max = 500) String notes) {}
