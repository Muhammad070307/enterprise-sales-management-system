package com.esms.purchases;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record PurchaseOrderRequest(
        @NotNull Long supplierId,

        @NotEmpty
        List<@Valid PurchaseOrderItemRequest> items,

        @Size(max = 1000)
        String notes
) {
}
