package com.stockflow.dto.request;
import com.stockflow.entity.MovementType; import jakarta.validation.constraints.*; import java.math.BigDecimal;
public record StockMovementRequest(@NotNull Long productId,@NotNull Long warehouseId,@NotNull MovementType type,@NotNull BigDecimal quantity,@Size(max=120) String reference,@Size(max=500) String notes){}
