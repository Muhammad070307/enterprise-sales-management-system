package com.esms.products;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record ProductRequest(

        @NotBlank(message = "Product SKU is required")
        @Size(max = 60)
        String sku,

        @NotBlank(message = "Product name is required")
        @Size(max = 150)
        String name,

        @Size(max = 1000)
        String description,

        @NotNull(message = "Category is required")
        Long categoryId,

        @NotNull(message = "Cost price is required")
        @Digits(
                integer = 10,
                fraction = 2,
                message = "Cost price must have up to 10 integer digits and 2 decimal places"
        )
        @DecimalMin(value = "0.00", message = "Cost price cannot be negative")
        BigDecimal costPrice,

        @NotNull(message = "Selling price is required")
        @Digits(
                integer = 10,
                fraction = 2,
                message = "Selling price must have up to 10 integer digits and 2 decimal places"
        )
        @DecimalMin(value = "0.00", message = "Selling price cannot be negative")
        BigDecimal sellingPrice,

        @NotNull(message = "Minimum stock level is required")
        @Min(value = 0, message = "Minimum stock level cannot be negative")
        Integer minimumStockLevel,

        Boolean active
) {
}