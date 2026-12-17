
package com.esms.finance;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record RefundResponse(
    Long id,
    Long paymentId,
    String refundReference,
    BigDecimal amount,
    String reason,
    LocalDateTime refundedAt
) {}
