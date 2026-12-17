package com.esms.inventory;

import java.time.LocalDateTime;

public record InventoryMovementResponse(
        Long id,
        Long productId,
        String productSku,
        String productName,
        InventoryMovementType movementType,
        Integer previousQuantity,
        Integer quantityChange,
        Integer newQuantity,
        String reason,
        String reference,
        String performedBy,
        LocalDateTime createdAt
) {}