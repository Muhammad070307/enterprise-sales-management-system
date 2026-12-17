
package com.esms.finance;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record PaymentRequest(
    @NotNull
    @DecimalMin("0.01")
    BigDecimal amount,

    @NotNull
    PaymentMethod method,

    @Size(max = 100)
    String paymentReference,

    @Size(max = 1000)
    String notes
) {}