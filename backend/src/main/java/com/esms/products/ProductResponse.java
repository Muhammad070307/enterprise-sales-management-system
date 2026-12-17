package com.esms.products;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record ProductResponse(
        Long id,
        String sku,
        String name,
        String description,
        Long categoryId,
        String categoryName,
        BigDecimal costPrice,
        BigDecimal sellingPrice,
        Integer stockQuantity,
        Integer minimumStockLevel,
        boolean active,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}