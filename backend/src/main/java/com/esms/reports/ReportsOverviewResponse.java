package com.esms.reports;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record ReportsOverviewResponse(
        LocalDateTime generatedAt,
        SalesSummary sales,
        FinanceSummary finance,
        InventorySummary inventory,
        CustomerSummary customers,
        ProcurementSummary procurement
) {
    public record SalesSummary(
            long totalOrders,
            long draftOrders,
            long confirmedOrders,
            long completedOrders,
            long cancelledOrders,
            BigDecimal totalOrderValue
    ) {}

    public record FinanceSummary(
            long totalInvoices,
            long paidInvoices,
            BigDecimal totalInvoiced,
            BigDecimal invoiceAmountPaid,
            BigDecimal outstandingBalance,
            long totalPayments,
            BigDecimal grossPaymentsReceived,
            BigDecimal totalRefunds,
            BigDecimal netPaymentsReceived
    ) {}

    public record InventorySummary(
            long totalProducts,
            long activeProducts,
            long totalUnitsInStock,
            long lowStockProducts,
            BigDecimal stockValueAtCost,
            BigDecimal stockValueAtSellingPrice
    ) {}

    public record CustomerSummary(
            long totalCustomers,
            long activeCustomers
    ) {}

    public record ProcurementSummary(
            long totalSuppliers,
            long activeSuppliers,
            long totalPurchaseOrders,
            BigDecimal totalPurchaseOrderValue
    ) {}
}
