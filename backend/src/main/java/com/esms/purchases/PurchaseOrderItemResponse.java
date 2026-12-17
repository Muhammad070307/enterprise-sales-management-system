package com.esms.purchases;

import java.math.BigDecimal;

public record PurchaseOrderItemResponse(
        Long id,
        Long productId,
        String sku,
        String productName,
        Integer quantity,
        Integer receivedQuantity,
        Integer remainingQuantity,
        BigDecimal unitCost,
        BigDecimal lineTotal
) {
}
