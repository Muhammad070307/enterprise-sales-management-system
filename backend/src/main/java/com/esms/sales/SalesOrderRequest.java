package com.esms.sales;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.util.List;

public record SalesOrderRequest(
    @NotNull(message = "Customer ID is required")
    Long customerId,

    @NotEmpty(message = "At least one product is required")
    List<@Valid SalesOrderItemRequest> items,

    @DecimalMin(value = "0.00", message = "Discount cannot be negative")
    BigDecimal discountAmount,

    @DecimalMin(value = "0.00", message = "Tax rate cannot be negative")
    @DecimalMax(value = "100.00", message = "Tax rate cannot exceed 100")
    BigDecimal taxRate,

    @Size(max = 1000, message = "Notes cannot exceed 1000 characters")
    String notes
) {}