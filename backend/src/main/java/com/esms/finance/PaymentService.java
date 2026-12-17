
package com.esms.finance;

import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final RefundRepository refundRepository;
    private final InvoiceRepository invoiceRepository;

    public PaymentService(
        PaymentRepository paymentRepository,
        RefundRepository refundRepository,
        InvoiceRepository invoiceRepository
    ) {
        this.paymentRepository = paymentRepository;
        this.refundRepository = refundRepository;
        this.invoiceRepository = invoiceRepository;
    }

    @Transactional
    public PaymentResponse recordPayment(
        Long invoiceId,
        PaymentRequest request
    ) {
        Invoice invoice = invoiceRepository.findByIdForUpdate(invoiceId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Invoice not found."
            ));

        if (invoice.getStatus() == InvoiceStatus.VOID) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Payments cannot be recorded against a void invoice."
            );
        }

        BigDecimal amount = request.amount().setScale(2, RoundingMode.HALF_UP);
        BigDecimal balanceDue = invoice.getBalanceDue();

        if (balanceDue == null || balanceDue.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "This invoice has no outstanding balance."
            );
        }

        if (amount.compareTo(balanceDue) > 0) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Payment cannot exceed the outstanding invoice balance."
            );
        }

        Payment payment = new Payment();
        payment.setInvoice(invoice);
        payment.setAmount(amount);
        payment.setRefundedAmount(BigDecimal.ZERO.setScale(2));
        payment.setMethod(request.method());
        payment.setStatus(PaymentStatus.COMPLETED);
        payment.setNotes(request.notes());

        String reference = request.paymentReference();

        if (reference == null || reference.isBlank()) {
            reference = generateReference("PAY");
        }

        payment.setPaymentReference(reference.trim());

        Payment savedPayment = paymentRepository.save(payment);

        BigDecimal amountPaid = invoice.getAmountPaid()
            .add(amount)
            .setScale(2, RoundingMode.HALF_UP);

        invoice.setAmountPaid(amountPaid);
        invoice.setBalanceDue(
            invoice.getTotalAmount().subtract(amountPaid)
                .setScale(2, RoundingMode.HALF_UP)
        );

        updateInvoiceStatus(invoice);
        invoiceRepository.save(invoice);

        return toPaymentResponse(savedPayment);
    }

    @Transactional
    public RefundResponse refundPayment(
        Long paymentId,
        RefundRequest request
    ) {
        Payment payment = paymentRepository.findByIdForUpdate(paymentId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Payment not found."
            ));

        Invoice invoice = invoiceRepository.findByIdForUpdate(
            payment.getInvoice().getId()
        ).orElseThrow(() -> new ResponseStatusException(
            HttpStatus.NOT_FOUND, "Invoice not found."
        ));

        BigDecimal refundAmount = request.amount()
            .setScale(2, RoundingMode.HALF_UP);

        BigDecimal refundedAmount = payment.getRefundedAmount() == null
            ? BigDecimal.ZERO
            : payment.getRefundedAmount();

        BigDecimal refundableAmount = payment.getAmount()
            .subtract(refundedAmount);

        if (refundAmount.compareTo(refundableAmount) > 0) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Refund cannot exceed the unrefunded payment amount."
            );
        }

        BigDecimal currentPaid = invoice.getAmountPaid();

        if (currentPaid.compareTo(refundAmount) < 0) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Refund exceeds the invoice's recorded amount paid."
            );
        }

        Refund refund = new Refund();
        refund.setPayment(payment);
        refund.setRefundReference(generateReference("REF"));
        refund.setAmount(refundAmount);
        refund.setReason(request.reason().trim());

        Refund savedRefund = refundRepository.save(refund);

        BigDecimal newRefundedAmount = refundedAmount.add(refundAmount);
        payment.setRefundedAmount(newRefundedAmount);

        if (newRefundedAmount.compareTo(payment.getAmount()) == 0) {
            payment.setStatus(PaymentStatus.REFUNDED);
        } else {
            payment.setStatus(PaymentStatus.PARTIALLY_REFUNDED);
        }

        paymentRepository.save(payment);

        BigDecimal newAmountPaid = currentPaid.subtract(refundAmount)
            .setScale(2, RoundingMode.HALF_UP);

        invoice.setAmountPaid(newAmountPaid);
        invoice.setBalanceDue(
            invoice.getTotalAmount().subtract(newAmountPaid)
                .setScale(2, RoundingMode.HALF_UP)
        );

        updateInvoiceStatus(invoice);
        invoiceRepository.save(invoice);

        return toRefundResponse(savedRefund);
    }

    @Transactional(readOnly = true)
    public PaymentResponse getById(Long id) {
        Payment payment = paymentRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Payment not found."
            ));

        return toPaymentResponse(payment);
    }

    @Transactional(readOnly = true)
    public List<PaymentResponse> getAll() {
        return paymentRepository.findAll(
            Sort.by(Sort.Direction.DESC, "createdAt")
        ).stream().map(this::toPaymentResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<PaymentResponse> getByInvoice(Long invoiceId) {
        if (!invoiceRepository.existsById(invoiceId)) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Invoice not found."
            );
        }

        return paymentRepository
            .findByInvoiceIdOrderByCreatedAtDesc(invoiceId)
            .stream()
            .map(this::toPaymentResponse)
            .toList();
    }

    @Transactional(readOnly = true)
    public List<RefundResponse> getRefunds(Long paymentId) {
        if (!paymentRepository.existsById(paymentId)) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Payment not found."
            );
        }

        return refundRepository
            .findByPaymentIdOrderByRefundedAtDesc(paymentId)
            .stream()
            .map(this::toRefundResponse)
            .toList();
    }

    private void updateInvoiceStatus(Invoice invoice) {
        BigDecimal paid = invoice.getAmountPaid();
        BigDecimal balance = invoice.getBalanceDue();

        if (balance.compareTo(BigDecimal.ZERO) == 0) {
            invoice.setStatus(InvoiceStatus.PAID);
        } else if (paid.compareTo(BigDecimal.ZERO) > 0) {
            invoice.setStatus(InvoiceStatus.PARTIALLY_PAID);
        } else if (invoice.getDueDate().isBefore(LocalDate.now())) {
            invoice.setStatus(InvoiceStatus.OVERDUE);
        } else {
            invoice.setStatus(InvoiceStatus.ISSUED);
        }
    }

    private String generateReference(String prefix) {
        return prefix + "-" + System.currentTimeMillis() + "-"
            + UUID.randomUUID().toString()
                .substring(0, 8).toUpperCase();
    }

    private PaymentResponse toPaymentResponse(Payment payment) {
        BigDecimal refunded = payment.getRefundedAmount() == null
            ? BigDecimal.ZERO
            : payment.getRefundedAmount();

        return new PaymentResponse(
            payment.getId(),
            payment.getInvoice().getId(),
            payment.getInvoice().getInvoiceNumber(),
            payment.getPaymentReference(),
            payment.getAmount(),
            refunded,
            payment.getAmount().subtract(refunded),
            payment.getMethod(),
            payment.getStatus(),
            payment.getReceivedAt(),
            payment.getNotes(),
            payment.getCreatedAt()
        );
    }

    private RefundResponse toRefundResponse(Refund refund) {
        return new RefundResponse(
            refund.getId(),
            refund.getPayment().getId(),
            refund.getRefundReference(),
            refund.getAmount(),
            refund.getReason(),
            refund.getRefundedAt()
        );
    }
}
