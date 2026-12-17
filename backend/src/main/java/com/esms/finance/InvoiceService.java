package com.esms.finance;

import com.esms.customers.CustomerRepository;
import com.esms.sales.SalesOrder;
import com.esms.sales.SalesOrderRepository;
import com.esms.sales.SalesOrderStatus;
import jakarta.transaction.Transactional;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
public class InvoiceService {

    private final InvoiceRepository invoiceRepository;
    private final SalesOrderRepository salesOrderRepository;
    private final CustomerRepository customerRepository;

    public InvoiceService(
            InvoiceRepository invoiceRepository,
            SalesOrderRepository salesOrderRepository,
            CustomerRepository customerRepository) {

        this.invoiceRepository = invoiceRepository;
        this.salesOrderRepository = salesOrderRepository;
        this.customerRepository = customerRepository;
    }

    @Transactional
    public InvoiceResponse createFromOrder(
            Long orderId,
            InvoiceCreateRequest request) {

        SalesOrder order = salesOrderRepository.findById(orderId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Sales order not found"));

        if (order.getStatus() != SalesOrderStatus.CONFIRMED
                && order.getStatus() != SalesOrderStatus.COMPLETED) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Only confirmed or completed sales orders can be invoiced");
        }

        if (invoiceRepository.existsBySalesOrderId(orderId)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "An invoice already exists for this sales order");
        }

        LocalDate issueDate = LocalDate.now();

        LocalDate dueDate = request.dueDate() == null
                ? issueDate.plusDays(30)
                : request.dueDate();

        if (dueDate.isBefore(issueDate)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invoice due date cannot be before its issue date");
        }

        Invoice invoice = new Invoice();

        invoice.setInvoiceNumber(generateInvoiceNumber());
        invoice.setSalesOrder(order);
        invoice.setCustomer(order.getCustomer());

        invoice.setStatus(InvoiceStatus.ISSUED);

        invoice.setSubtotal(order.getSubtotal());
        invoice.setDiscountAmount(order.getDiscountAmount());
        invoice.setTaxRate(order.getTaxRate());
        invoice.setTaxAmount(order.getTaxAmount());
        invoice.setTotalAmount(order.getTotalAmount());

        invoice.setAmountPaid(BigDecimal.ZERO.setScale(2));
        invoice.setBalanceDue(order.getTotalAmount());

        invoice.setIssueDate(issueDate);
        invoice.setDueDate(dueDate);
        invoice.setNotes(request.notes());

        Invoice saved = invoiceRepository.save(invoice);

        return toResponse(saved);
    }

    @Transactional
    public InvoiceResponse getById(Long id) {

        Invoice invoice = invoiceRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Invoice not found"));

        return toResponse(invoice);
    }

    @Transactional
    public InvoiceResponse getByInvoiceNumber(String invoiceNumber) {

        Invoice invoice = invoiceRepository
                .findByInvoiceNumber(invoiceNumber)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Invoice not found"));

        return toResponse(invoice);
    }

    @Transactional
    public List<InvoiceResponse> getAll() {

        return invoiceRepository.findAll(
                        Sort.by(Sort.Direction.DESC, "createdAt"))
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public List<InvoiceResponse> getByCustomer(Long customerId) {

        if (!customerRepository.existsById(customerId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Customer not found");
        }

        return invoiceRepository
                .findByCustomerIdOrderByCreatedAtDesc(customerId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    private String generateInvoiceNumber() {

        return "INV-" + System.currentTimeMillis() + "-"
                + UUID.randomUUID()
                .toString()
                .substring(0, 6)
                .toUpperCase();
    }

    private InvoiceResponse toResponse(Invoice invoice) {

        SalesOrder order = invoice.getSalesOrder();

        return new InvoiceResponse(
                invoice.getId(),
                invoice.getInvoiceNumber(),

                order.getId(),
                order.getOrderNumber(),

                invoice.getCustomer().getId(),
                invoice.getCustomer().getFullName(),

                invoice.getStatus(),

                invoice.getSubtotal(),
                invoice.getDiscountAmount(),
                invoice.getTaxRate(),
                invoice.getTaxAmount(),
                invoice.getTotalAmount(),

                invoice.getAmountPaid(),
                invoice.getBalanceDue(),

                invoice.getIssueDate(),
                invoice.getDueDate(),

                invoice.getNotes(),

                invoice.getCreatedAt(),
                invoice.getUpdatedAt()
        );
    }
}