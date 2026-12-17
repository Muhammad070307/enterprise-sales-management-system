package com.esms.purchases;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record PurchaseReceiptItemRequest(
        @NotNull Long purchaseOrderItemId,

        @NotNull
        @Min(1)
        Integer quantity
) {
}
