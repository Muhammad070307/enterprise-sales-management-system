
package com.esms.finance;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PaymentResponse(
    Long id,
    Long invoiceId,
    String invoiceNumber,
    String paymentReference,
    BigDecimal amount,
    BigDecimal refundedAmount,
    BigDecimal netAmount,
    PaymentMethod method,
    PaymentStatus status,
    LocalDateTime receivedAt,
    String notes,
    LocalDateTime createdAt
) {}