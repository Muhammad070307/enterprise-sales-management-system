package com.esms.inventory;

public record InventoryStockResponse(
        Long productId,
        String sku,
        String productName,
        Integer stockQuantity,
        Integer minimumStockLevel,
        boolean lowStock
) {}