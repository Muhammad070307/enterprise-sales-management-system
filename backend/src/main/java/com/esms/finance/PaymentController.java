
package com.esms.finance;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/payments")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping("/invoice/{invoiceId}")
    @PreAuthorize("hasAuthority('payments.record')")
    public ResponseEntity<PaymentResponse> recordPayment(
        @PathVariable Long invoiceId,
        @Valid @RequestBody PaymentRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(paymentService.recordPayment(invoiceId, request));
    }

    @GetMapping
    @PreAuthorize("hasAuthority('payments.view')")
    public ResponseEntity<List<PaymentResponse>> getAllPayments() {
        return ResponseEntity.ok(paymentService.getAll());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('payments.view')")
    public ResponseEntity<PaymentResponse> getPayment(
        @PathVariable Long id
    ) {
        return ResponseEntity.ok(paymentService.getById(id));
    }

    @GetMapping("/invoice/{invoiceId}")
    @PreAuthorize("hasAuthority('payments.view')")
    public ResponseEntity<List<PaymentResponse>> getInvoicePayments(
        @PathVariable Long invoiceId
    ) {
        return ResponseEntity.ok(paymentService.getByInvoice(invoiceId));
    }

    @PostMapping("/{paymentId}/refunds")
    @PreAuthorize("hasAuthority('payments.refund')")
    public ResponseEntity<RefundResponse> refundPayment(
        @PathVariable Long paymentId,
        @Valid @RequestBody RefundRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(paymentService.refundPayment(paymentId, request));
    }

    @GetMapping("/{paymentId}/refunds")
    @PreAuthorize("hasAuthority('payments.view')")
    public ResponseEntity<List<RefundResponse>> getPaymentRefunds(
        @PathVariable Long paymentId
    ) {
        return ResponseEntity.ok(paymentService.getRefunds(paymentId));
    }
}