
import {
  Component,
  OnInit,
  inject,
  ChangeDetectorRef
} from '@angular/core';

import { CommonModule } from '@angular/common';
import { Api } from '../../../core/services/api';

interface ReportsOverview {
  sales: {
    totalOrders: number;
    draftOrders: number;
    confirmedOrders: number;
    completedOrders: number;
    cancelledOrders: number;
    totalOrderValue: number;
  };

  finance: {
    totalInvoices: number;
    paidInvoices: number;
    totalInvoiced: number;
    invoiceAmountPaid: number;
    outstandingBalance: number;
    totalPayments: number;
    grossPaymentsReceived: number;
    totalRefunds: number;
    netPaymentsReceived: number;
  };

  inventory: {
    totalProducts: number;
    activeProducts: number;
    totalUnitsInStock: number;
    lowStockProducts: number;
    stockValueAtCost: number;
    stockValueAtSellingPrice: number;
  };

  customers: {
    totalCustomers: number;
    activeCustomers: number;
  };

  procurement: {
    totalSuppliers: number;
    activeSuppliers: number;
    totalPurchaseOrders: number;
    totalPurchaseOrderValue: number;
  };

  generatedAt: string;
}

interface ApiResponse<T> {
  success: boolean;
  message: string;
  data: T;
}

interface ReportCard {
  section: string;
  label: string;
  value: string;
  type?: string;
}

interface ReportSection {
  title: string;
  cards: ReportCard[];
}

@Component({
  selector: 'app-reports',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './reports.html',
  styleUrl: './reports.scss'
})
export class Reports implements OnInit {

  private api = inject(Api);
  private cdr = inject(ChangeDetectorRef);

  report: ReportsOverview | null = null;
  loading = true;
  errorMessage = '';

  currentPage = 1;
  readonly pageSize = 10;

  get reportCards(): ReportCard[] {
    if (!this.report) return [];

    const r = this.report;

    return [
      // Sales Performance
      { section: 'Sales Performance', label: 'Total Orders', value: this.formatNumber(r.sales.totalOrders) },
      { section: 'Sales Performance', label: 'Total Sales Value', value: this.formatCurrency(r.sales.totalOrderValue) },
      { section: 'Sales Performance', label: 'Confirmed Orders', value: this.formatNumber(r.sales.confirmedOrders) },
      { section: 'Sales Performance', label: 'Completed Orders', value: this.formatNumber(r.sales.completedOrders) },
      { section: 'Sales Performance', label: 'Draft Orders', value: this.formatNumber(r.sales.draftOrders) },
      { section: 'Sales Performance', label: 'Cancelled Orders', value: this.formatNumber(r.sales.cancelledOrders) },

      // Finance Overview
      { section: 'Finance Overview', label: 'Total Invoiced', value: this.formatCurrency(r.finance.totalInvoiced) },
      { section: 'Finance Overview', label: 'Amount Paid', value: this.formatCurrency(r.finance.invoiceAmountPaid), type: 'positive' },
      { section: 'Finance Overview', label: 'Outstanding Balance', value: this.formatCurrency(r.finance.outstandingBalance), type: 'warning' },
      { section: 'Finance Overview', label: 'Net Payments Received', value: this.formatCurrency(r.finance.netPaymentsReceived) },
      { section: 'Finance Overview', label: 'Total Payments', value: this.formatNumber(r.finance.totalPayments) },
      { section: 'Finance Overview', label: 'Total Refunds', value: this.formatCurrency(r.finance.totalRefunds) },

      // Inventory Overview
      { section: 'Inventory Overview', label: 'Total Products', value: this.formatNumber(r.inventory.totalProducts) },
      { section: 'Inventory Overview', label: 'Active Products', value: this.formatNumber(r.inventory.activeProducts) },
      { section: 'Inventory Overview', label: 'Units in Stock', value: this.formatNumber(r.inventory.totalUnitsInStock) },
      { section: 'Inventory Overview', label: 'Low Stock Products', value: this.formatNumber(r.inventory.lowStockProducts), type: 'warning' },
      { section: 'Inventory Overview', label: 'Stock Value at Cost', value: this.formatCurrency(r.inventory.stockValueAtCost) },
      { section: 'Inventory Overview', label: 'Stock Value at Selling Price', value: this.formatCurrency(r.inventory.stockValueAtSellingPrice) },

      // Customer Overview
      { section: 'Customer Overview', label: 'Total Customers', value: this.formatNumber(r.customers.totalCustomers) },
      { section: 'Customer Overview', label: 'Active Customers', value: this.formatNumber(r.customers.activeCustomers) },

      // Procurement Overview
      { section: 'Procurement Overview', label: 'Total Suppliers', value: this.formatNumber(r.procurement.totalSuppliers) },
      { section: 'Procurement Overview', label: 'Active Suppliers', value: this.formatNumber(r.procurement.activeSuppliers) },
      { section: 'Procurement Overview', label: 'Purchase Orders', value: this.formatNumber(r.procurement.totalPurchaseOrders) },
      { section: 'Procurement Overview', label: 'Purchase Order Value', value: this.formatCurrency(r.procurement.totalPurchaseOrderValue) }
    ];
  }

  get totalPages(): number {
    return Math.max(1, Math.ceil(this.reportCards.length / this.pageSize));
  }

  get paginatedSections(): ReportSection[] {
    const start = (this.currentPage - 1) * this.pageSize;
    const cards = this.reportCards.slice(start, start + this.pageSize);

    const sections: ReportSection[] = [];

    cards.forEach(card => {
      let section = sections.find(s => s.title === card.section);

      if (!section) {
        section = { title: card.section, cards: [] };
        sections.push(section);
      }

      section.cards.push(card);
    });

    return sections;
  }

  get firstCardNumber(): number {
    return this.reportCards.length === 0
      ? 0
      : (this.currentPage - 1) * this.pageSize + 1;
  }

  get lastCardNumber(): number {
    return Math.min(this.currentPage * this.pageSize, this.reportCards.length);
  }

  ngOnInit(): void {
    this.loadReports();
  }

  loadReports(): void {
    this.loading = true;
    this.errorMessage = '';
    this.currentPage = 1;
    this.cdr.detectChanges();

    this.api.get<ApiResponse<ReportsOverview>>('/reports/overview')
      .subscribe({
        next: (response) => {
          if (response.success && response.data) {
            this.report = response.data;
          } else {
            this.errorMessage =
              'The reports response did not contain valid data.';
          }

          this.loading = false;
          this.cdr.detectChanges();
        },

        error: (error) => {
          this.errorMessage =
            error.status === 401 || error.status === 403
              ? 'You are not authorized to view reports. Please sign in again or contact your administrator.'
              : 'Unable to load reports. Please check that the backend is running and try again.';

          this.loading = false;
          this.cdr.detectChanges();
        }
      });
  }

  previousPage(): void {
    if (this.currentPage > 1) {
      this.currentPage--;
      this.cdr.detectChanges();
    }
  }

  nextPage(): void {
    if (this.currentPage < this.totalPages) {
      this.currentPage++;
      this.cdr.detectChanges();
    }
  }

  formatCurrency(value: number | null | undefined): string {
    return new Intl.NumberFormat('en-NG', {
      style: 'currency',
      currency: 'NGN',
      maximumFractionDigits: 2
    }).format(value ?? 0);
  }

  formatNumber(value: number | null | undefined): string {
    return new Intl.NumberFormat('en-NG').format(value ?? 0);
  }
}
