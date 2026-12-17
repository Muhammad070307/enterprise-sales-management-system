package com.esms.reports;

import com.esms.customers.Customer;
import com.esms.customers.CustomerRepository;
import com.esms.finance.Invoice;
import com.esms.finance.InvoiceRepository;
import com.esms.finance.Payment;
import com.esms.finance.PaymentRepository;
import com.esms.finance.Refund;
import com.esms.finance.RefundRepository;
import com.esms.inventory.InventoryMovementRepository;
import com.esms.products.Product;
import com.esms.products.ProductRepository;
import com.esms.purchases.PurchaseOrder;
import com.esms.purchases.PurchaseOrderRepository;
import com.esms.sales.SalesOrder;
import com.esms.sales.SalesOrderRepository;
import com.esms.suppliers.Supplier;
import com.esms.suppliers.SupplierRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;

@Service
public class ReportsService {

    private final SalesOrderRepository salesOrderRepository;
    private final InvoiceRepository invoiceRepository;
    private final PaymentRepository paymentRepository;
    private final RefundRepository refundRepository;
    private final ProductRepository productRepository;
    private final CustomerRepository customerRepository;
    private final SupplierRepository supplierRepository;
    private final PurchaseOrderRepository purchaseOrderRepository;

    public ReportsService(
            SalesOrderRepository salesOrderRepository,
            InvoiceRepository invoiceRepository,
            PaymentRepository paymentRepository,
            RefundRepository refundRepository,
            ProductRepository productRepository,
            CustomerRepository customerRepository,
            SupplierRepository supplierRepository,
            PurchaseOrderRepository purchaseOrderRepository) {

        this.salesOrderRepository = salesOrderRepository;
        this.invoiceRepository = invoiceRepository;
        this.paymentRepository = paymentRepository;
        this.refundRepository = refundRepository;
        this.productRepository = productRepository;
        this.customerRepository = customerRepository;
        this.supplierRepository = supplierRepository;
        this.purchaseOrderRepository = purchaseOrderRepository;
    }

    @Transactional(readOnly = true)
    public ReportsOverviewResponse getOverview() {

        List<SalesOrder> orders = salesOrderRepository.findAll();
        List<Invoice> invoices = invoiceRepository.findAll();
        List<Payment> payments = paymentRepository.findAll();
        List<Refund> refunds = refundRepository.findAll();
        List<Product> products = productRepository.findAll();
        List<Customer> customers = customerRepository.findAll();
        List<Supplier> suppliers = supplierRepository.findAll();
        List<PurchaseOrder> purchases = purchaseOrderRepository.findAll();

        BigDecimal totalOrderValue =
                sum(orders, SalesOrder::getTotalAmount);

        var sales = new ReportsOverviewResponse.SalesSummary(
                orders.size(),
                countStatus(orders, "DRAFT"),
                countStatus(orders, "CONFIRMED"),
                countStatus(orders, "COMPLETED"),
                countStatus(orders, "CANCELLED"),
                totalOrderValue
        );

        BigDecimal totalInvoiced =
                sum(invoices, Invoice::getTotalAmount);

        BigDecimal invoiceAmountPaid =
                sum(invoices, Invoice::getAmountPaid);

        BigDecimal outstandingBalance =
                sum(invoices, Invoice::getBalanceDue);

        BigDecimal grossPayments =
                sum(payments, Payment::getAmount);

        BigDecimal totalRefunds =
                sum(refunds, Refund::getAmount);

        BigDecimal netPayments =
                grossPayments.subtract(totalRefunds);

        var finance = new ReportsOverviewResponse.FinanceSummary(
                invoices.size(),
                countStatus(invoices, "PAID"),
                totalInvoiced,
                invoiceAmountPaid,
                outstandingBalance,
                payments.size(),
                grossPayments,
                totalRefunds,
                netPayments
        );

        long totalUnits = products.stream()
                .mapToLong(p -> number(p.getStockQuantity()).longValue())
                .sum();

        long lowStockCount = products.stream()
                .filter(p -> Integer.compare(p.getStockQuantity(), p.getMinimumStockLevel()) <= 0)
                .count();

        BigDecimal stockCostValue = products.stream()
                .map(p -> number(p.getCostPrice())
                        .multiply(BigDecimal.valueOf(
                                number(p.getStockQuantity()).longValue())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal stockSellingValue = products.stream()
                .map(p -> number(p.getSellingPrice())
                        .multiply(BigDecimal.valueOf(
                                number(p.getStockQuantity()).longValue())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        var inventory = new ReportsOverviewResponse.InventorySummary(
                products.size(),
                countActive(products, p -> Boolean.TRUE.equals(p.isActive())),
                totalUnits,
                lowStockCount,
                stockCostValue,
                stockSellingValue
        );

        var customerSummary = new ReportsOverviewResponse.CustomerSummary(
                customers.size(),
                countActive(customers, c -> Boolean.TRUE.equals(c.isActive()))
        );

        var procurement = new ReportsOverviewResponse.ProcurementSummary(
                suppliers.size(),
                countActive(suppliers, s -> Boolean.TRUE.equals(s.isActive())),
                purchases.size(),
                sum(purchases, PurchaseOrder::getTotalAmount)
        );

        return new ReportsOverviewResponse(
                LocalDateTime.now(),
                sales,
                finance,
                inventory,
                customerSummary,
                procurement
        );
    }

    private <T> BigDecimal sum(
            List<T> items,
            Function<T, BigDecimal> extractor) {

        return items.stream()
                .map(extractor)
                .map(ReportsService::number)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private <T> long countStatus(List<T> items, String expectedStatus) {
        return items.stream()
                .filter(item -> {
                    try {
                        Object status = item.getClass()
                                .getMethod("getStatus")
                                .invoke(item);

                        return expectedStatus.equalsIgnoreCase(
                                String.valueOf(status));
                    } catch (ReflectiveOperationException exception) {
                        throw new IllegalStateException(
                                "Unable to read report status.", exception);
                    }
                })
                .count();
    }

    private <T> long countActive(
            List<T> items,
            Predicate<T> predicate) {

        return items.stream().filter(predicate).count();
    }

    private static BigDecimal number(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private static Number number(Number value) {
        return value == null ? 0 : value;
    }
}
