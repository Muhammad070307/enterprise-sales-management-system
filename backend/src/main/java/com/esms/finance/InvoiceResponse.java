package com.esms.finance;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record InvoiceResponse(

        Long id,
        String invoiceNumber,

        Long salesOrderId,
        String orderNumber,

        Long customerId,
        String customerName,

        InvoiceStatus status,

        BigDecimal subtotal,
        BigDecimal discountAmount,
        BigDecimal taxRate,
        BigDecimal taxAmount,
        BigDecimal totalAmount,

        BigDecimal amountPaid,
        BigDecimal balanceDue,

        LocalDate issueDate,
        LocalDate dueDate,

        String notes,

        LocalDateTime createdAt,
        LocalDateTime updatedAt

) {
}