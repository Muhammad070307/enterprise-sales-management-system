package com.esms.finance;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/invoices")
public class InvoiceController {

    private final InvoiceService invoiceService;

    public InvoiceController(InvoiceService invoiceService) {
        this.invoiceService = invoiceService;
    }

    @PostMapping("/from-order/{orderId}")
    @PreAuthorize("hasAuthority('invoices.create')")
    public ResponseEntity<InvoiceResponse> createFromOrder(
            @PathVariable Long orderId,
            @Valid @RequestBody InvoiceCreateRequest request) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(invoiceService.createFromOrder(orderId, request));
    }

    @GetMapping
    @PreAuthorize("hasAuthority('invoices.view')")
    public ResponseEntity<List<InvoiceResponse>> getAll() {
        return ResponseEntity.ok(invoiceService.getAll());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('invoices.view')")
    public ResponseEntity<InvoiceResponse> getById(
            @PathVariable Long id) {

        return ResponseEntity.ok(invoiceService.getById(id));
    }

    @GetMapping("/number/{invoiceNumber}")
    @PreAuthorize("hasAuthority('invoices.view')")
    public ResponseEntity<InvoiceResponse> getByInvoiceNumber(
            @PathVariable String invoiceNumber) {

        return ResponseEntity.ok(
                invoiceService.getByInvoiceNumber(invoiceNumber));
    }

    @GetMapping("/customer/{customerId}")
    @PreAuthorize("hasAuthority('invoices.view')")
    public ResponseEntity<List<InvoiceResponse>> getByCustomer(
            @PathVariable Long customerId) {

        return ResponseEntity.ok(
                invoiceService.getByCustomer(customerId));
    }
}