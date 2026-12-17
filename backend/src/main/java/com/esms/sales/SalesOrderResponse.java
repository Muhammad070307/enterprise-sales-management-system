package com.esms.sales;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record SalesOrderResponse(
    Long id,
    String orderNumber,
    Long customerId,
    String customerName,
    SalesOrderStatus status,
    BigDecimal subtotal,
    BigDecimal discountAmount,
    BigDecimal taxRate,
    BigDecimal taxAmount,
    BigDecimal totalAmount,
    String notes,
    List<SalesOrderItemResponse> items,
    LocalDateTime createdAt,
    LocalDateTime updatedAt
) {}