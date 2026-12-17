package com.esms.sales;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Min;

public record SalesOrderItemRequest(
    @NotNull(message = "Product ID is required")
    Long productId,

    @NotNull(message = "Quantity is required")
    @Min(value = 1, message = "Quantity must be at least 1")
    Integer quantity
) {}