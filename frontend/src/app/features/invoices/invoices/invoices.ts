import { Component, OnInit, inject, ChangeDetectorRef } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Api } from '../../../core/services/api';

interface Invoice {
  id: number;
  invoiceNumber: string;
  salesOrderId: number;
  orderNumber: string;
  customerId: number;
  customerName: string;
  status: string;
  subtotal: number;
  discountAmount: number;
  taxRate: number;
  taxAmount: number;
  totalAmount: number;
  amountPaid: number;
  balanceDue: number;
  issueDate: string;
  dueDate: string;
  notes?: string;
  createdAt: string;
  updatedAt: string;
}

interface SalesOrder {
  id: number;
  orderNumber: string;
  customerName: string;
  status: string;
  totalAmount: number;
}
@Component({
  selector: 'app-invoices',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './invoices.html',
  styleUrl: './invoices.scss'
})
export class Invoices implements OnInit {
private api = inject(Api);
private cdr = inject(ChangeDetectorRef);

  invoices: Invoice[] = [];
  eligibleOrders: SalesOrder[] = [];
  loadingOrders = false;
  selectedInvoice: Invoice | null = null;

  searchTerm = '';
  statusFilter = 'ALL';

  loading = false;
  saving = false;

  errorMessage = '';
  successMessage = '';

  showGenerateModal = false;
  showDetailsModal = false;

  generateForm = {
    orderId: null as number | null,
    dueDate: '',
    notes: ''
  };

  ngOnInit(): void {
    this.loadInvoices();
  }

 loadInvoices(): void {
  this.loading = true;
  this.errorMessage = '';
  this.cdr.detectChanges();

  this.api.get<Invoice[]>('/invoices').subscribe({
    next: (response) => {
      this.invoices = Array.isArray(response) ? response : [];
      this.loading = false;
      this.cdr.detectChanges();
    },
    error: (error) => {
      this.loading = false;
      this.errorMessage =
        error.error?.message || 'Unable to load invoices. Please check your connection and login.';
      this.cdr.detectChanges();
    }
  });
}

  get filteredInvoices(): Invoice[] {
    const term = this.searchTerm.trim().toLowerCase();

    return this.invoices.filter(invoice => {
      const matchesSearch =
        !term ||
        invoice.invoiceNumber?.toLowerCase().includes(term) ||
        invoice.customerName?.toLowerCase().includes(term) ||
        invoice.orderNumber?.toLowerCase().includes(term);

      const matchesStatus =
        this.statusFilter === 'ALL' ||
        invoice.status === this.statusFilter;

      return matchesSearch && matchesStatus;
    });
  }

  get totalInvoices(): number {
    return this.invoices.length;
  }

  get totalValue(): number {
    return this.invoices.reduce((sum, invoice) => sum + Number(invoice.totalAmount || 0), 0);
  }

  get totalPaid(): number {
    return this.invoices.reduce((sum, invoice) => sum + Number(invoice.amountPaid || 0), 0);
  }

  get totalOutstanding(): number {
    return this.invoices.reduce((sum, invoice) => sum + Number(invoice.balanceDue || 0), 0);
  }

  openDetails(invoice: Invoice): void {
    this.selectedInvoice = invoice;
    this.showDetailsModal = true;
  }

  closeDetails(): void {
    this.showDetailsModal = false;
    this.selectedInvoice = null;
  }

  openGenerateModal(): void {
  this.errorMessage = '';
  this.successMessage = '';

  this.generateForm = {
    orderId: null,
    dueDate: '',
    notes: ''
  };

  this.showGenerateModal = true;
  this.loadingOrders = true;
  this.cdr.detectChanges();

  this.api.get<SalesOrder[]>('/sales').subscribe({
    next: (response) => {
      const invoicedOrderIds = new Set(
        this.invoices.map(invoice => Number(invoice.salesOrderId))
      );

      this.eligibleOrders = (response ?? []).filter(order =>
        ['CONFIRMED', 'COMPLETED'].includes(order.status) &&
        !invoicedOrderIds.has(Number(order.id))
      );

      this.loadingOrders = false;
      this.cdr.detectChanges();
    },
    error: (error) => {
      this.loadingOrders = false;
      this.errorMessage =
        error.error?.message || 'Unable to load eligible sales orders.';
      this.cdr.detectChanges();
    }
  });
}

  closeGenerateModal(): void {
    this.showGenerateModal = false;
  }

  generateInvoice(): void {
    if (!this.generateForm.orderId || this.generateForm.orderId <= 0) {
      this.errorMessage = 'Enter a valid sales order ID.';
      return;
    }

    this.saving = true;
    this.errorMessage = '';

    const request = {
      dueDate: this.generateForm.dueDate || null,
      notes: this.generateForm.notes.trim() || null
    };

    this.api.post<Invoice>(
      `/invoices/from-order/${this.generateForm.orderId}`,
      request
    ).subscribe({
      next: (invoice) => {
        this.saving = false;
        this.cdr.detectChanges();
        this.showGenerateModal = false;
        this.successMessage = `Invoice ${invoice.invoiceNumber} generated successfully.`;
        this.loadInvoices();
      },
      error: (error) => {
        this.saving = false;
        this.cdr.detectChanges();
        this.errorMessage =
          error.error?.message || 'Invoice generation failed. Check the order status or whether an invoice already exists.';
      }
    });
  }

  statusClass(status: string): string {
    return (status || '').toLowerCase().replace('_', '-');
  }
}
