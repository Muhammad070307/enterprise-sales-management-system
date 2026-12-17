import { CommonModule } from '@angular/common';
import { Component, OnInit, inject, ChangeDetectorRef } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Api } from '../../../core/services/api';

interface Payment {
  id: number;
  invoiceId: number;
  invoiceNumber: string;
  paymentReference: string;
  amount: number;
  refundedAmount: number;
  netAmount: number;
  method: string;
  status: string;
  receivedAt: string;
  notes: string;
  createdAt: string;
}

interface Invoice {
  id: number;
  invoiceNumber: string;
  customerName: string;
  status: string;
  totalAmount: number;
  amountPaid: number;
  balanceDue: number;
}

interface Refund {
  id: number;
  paymentId: number;
  refundReference: string;
  amount: number;
  reason: string;
  refundedAt: string;
}

@Component({
  selector: 'app-payments',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './payments.html',
  styleUrl: './payments.scss'
})
export class Payments implements OnInit {
  private api = inject(Api);
  private cdr = inject(ChangeDetectorRef);

  payments: Payment[] = [];
  invoices: Invoice[] = [];
  refunds: Refund[] = [];

  loading = false;
  saving = false;
  errorMessage = '';
  successMessage = '';

  searchTerm = '';
  statusFilter = 'ALL';
  methodFilter = 'ALL';


  currentPage = 1;
  pageSize = 10;

 readonly pageSizeOptions = [1, 2, 10, 20, 50];


  showPaymentModal = false;
  showDetailsModal = false;
  showRefundModal = false;

  selectedPayment: Payment | null = null;

  paymentForm = {
    invoiceId: null as number | null,
    amount: null as number | null,
    method: 'BANK_TRANSFER',
    paymentReference: '',
    notes: ''
  };

  refundForm = {
    amount: null as number | null,
    reason: ''
  };

  readonly paymentMethods = [
    'CASH',
    'BANK_TRANSFER',
    'CARD',
    'MOBILE_MONEY',
    'CHEQUE',
    'OTHER'
  ];

  ngOnInit(): void {
    this.loadData();
  }

  
  loadData(): void {
    this.loading = true;
    this.errorMessage = '';
    this.cdr.detectChanges();

    this.api.get<Payment[]>('/payments').subscribe({
      next: data => {
        this.payments = data ?? [];
        console.log('Payments returned by API:', this.payments.length, this.payments);
        this.loading = false;
        this.cdr.detectChanges();
      },
      error: () => {
        this.loading = false;
        this.errorMessage = 'Unable to load payments. Please check your login and try again.';
        this.cdr.detectChanges();
      }
    });

  
    this.api.get<Invoice[]>('/invoices').subscribe({
      next: data => this.invoices = data ?? [],
      error: () => this.invoices = []
    });
  }

  get filteredPayments(): Payment[] {
    const term = this.searchTerm.trim().toLowerCase();

    return this.payments.filter(payment => {
      const matchesSearch =
        !term ||
        (payment.paymentReference ?? '').toLowerCase().includes(term) ||
        (payment.invoiceNumber ?? '').toLowerCase().includes(term) ||
        String(payment.id).includes(term);

      const matchesStatus =
        this.statusFilter === 'ALL' || payment.status === this.statusFilter;

      const matchesMethod =
        this.methodFilter === 'ALL' || payment.method === this.methodFilter;

      return matchesSearch && matchesStatus && matchesMethod;
    });
  }


  get totalPages(): number {
    return Math.max(1, Math.ceil(this.filteredPayments.length / this.pageSize));
  }

  get paginatedPayments(): Payment[] {
    const start = (this.currentPage - 1) * this.pageSize;
    return this.filteredPayments.slice(start, start + this.pageSize);
  }

  get startRecord(): number {
    return this.filteredPayments.length === 0
      ? 0
      : (this.currentPage - 1) * this.pageSize + 1;
  }

  get endRecord(): number {
    return Math.min(
      this.currentPage * this.pageSize,
      this.filteredPayments.length
    );
  }

  get pageNumbers(): number[] {
    return Array.from({ length: this.totalPages }, (_, i) => i + 1);
  }

  resetPagination(): void {
    this.currentPage = 1;
  }

  changePage(page: number): void {
    if (page >= 1 && page <= this.totalPages) {
      this.currentPage = page;
    }
  }

  changePageSize(size: number): void {
    this.pageSize = size;
    this.currentPage = 1;
  }


  get totalReceived(): number {
    return this.payments.reduce((sum, payment) => sum + Number(payment.amount || 0), 0);
  }

  get totalRefunded(): number {
    return this.payments.reduce((sum, payment) => sum + Number(payment.refundedAmount || 0), 0);
  }

  get totalNet(): number {
    return this.payments.reduce((sum, payment) => sum + Number(payment.netAmount || 0), 0);
  }

  get completedCount(): number {
    return this.payments.filter(payment => payment.status === 'COMPLETED').length;
  }

  get availableInvoices(): Invoice[] {
    return this.invoices.filter(invoice =>
      Number(invoice.balanceDue) > 0 && invoice.status !== 'VOID'
    );
  }

  openPaymentModal(): void {
    this.errorMessage = '';
    this.successMessage = '';
    this.paymentForm = {
      invoiceId: null,
      amount: null,
      method: 'BANK_TRANSFER',
      paymentReference: '',
      notes: ''
    };
    this.showPaymentModal = true;
  }

  recordPayment(): void {
    if (!this.paymentForm.invoiceId || !this.paymentForm.amount || this.paymentForm.amount <= 0) {
      this.errorMessage = 'Select an invoice and enter a valid payment amount.';
      return;
    }

    const invoice = this.invoices.find(item => item.id === this.paymentForm.invoiceId);

    if (!invoice || this.paymentForm.amount > Number(invoice.balanceDue)) {
      this.errorMessage = 'The payment amount cannot exceed the invoice balance.';
      return;
    }

    const payload = {
      amount: this.paymentForm.amount,
      method: this.paymentForm.method,
      paymentReference: this.paymentForm.paymentReference.trim() || null,
      notes: this.paymentForm.notes.trim() || null
    };

    this.saving = true;
    this.errorMessage = '';

    this.api.post<Payment>(`/payments/invoice/${this.paymentForm.invoiceId}`, payload).subscribe({
      next: () => {
        this.saving = false;
        this.showPaymentModal = false;
        this.successMessage = 'Payment recorded successfully.';
        this.loadData();
      },
      error: error => {
        this.saving = false;
        this.errorMessage = error?.error?.message || 'Unable to record payment. Please check the invoice balance and try again.';
      }
    });
  }

  openDetails(payment: Payment): void {
    this.selectedPayment = payment;
    this.refunds = [];
    this.showDetailsModal = true;

    this.api.get<Refund[]>(`/payments/${payment.id}/refunds`).subscribe({
      next: data => this.refunds = data ?? [],
      error: () => this.refunds = []
    });
  }

  openRefundModal(payment: Payment): void {
    this.selectedPayment = payment;
    this.refundForm = { amount: null, reason: '' };
    this.errorMessage = '';
    this.showRefundModal = true;
  }

  recordRefund(): void {
    if (!this.selectedPayment || !this.refundForm.amount || this.refundForm.amount <= 0 || !this.refundForm.reason.trim()) {
      this.errorMessage = 'Enter a valid refund amount and reason.';
      return;
    }

    const refundableBalance =
      Number(this.selectedPayment.amount) - Number(this.selectedPayment.refundedAmount);

    if (this.refundForm.amount > refundableBalance) {
      this.errorMessage = 'The refund cannot exceed the remaining refundable payment amount.';
      return;
    }

    this.saving = true;
    this.errorMessage = '';

    const payload = {
      amount: this.refundForm.amount,
      reason: this.refundForm.reason.trim()
    };

    this.api.post<Refund>(
      `/payments/${this.selectedPayment.id}/refunds`,
      payload
    ).subscribe({
      next: () => {
        this.saving = false;
        this.showRefundModal = false;
        this.showDetailsModal = false;
        this.successMessage = 'Refund recorded successfully.';
        this.loadData();
      },
      error: error => {
        this.saving = false;
        this.errorMessage = error?.error?.message || 'Unable to process refund. Please check the refundable balance.';
      }
    });
  }

  closeModals(): void {
    this.showPaymentModal = false;
    this.showDetailsModal = false;
    this.showRefundModal = false;
    this.errorMessage = '';
  }

  clearMessages(): void {
    this.errorMessage = '';
    this.successMessage = '';
  }
}
