
import { Component, OnInit, inject, ChangeDetectorRef } from '@angular/core';
import { RouterLink } from '@angular/router';
import { CurrencyPipe, DatePipe } from '@angular/common';
import { forkJoin, of, Observable } from 'rxjs';
import { catchError, finalize, timeout } from 'rxjs/operators';
import { Api } from '../../../core/services/api';

interface ApiEnvelope<T> {
  data: T;
}

interface Customer {
  id: number;
  fullName: string;
  companyName?: string;
}

interface Product {
  id: number;
  name: string;
  stockQuantity: number;
  minimumStockLevel: number;
}

interface SalesOrder {
  id: number;
  orderNumber: string;
  customerName: string;
  status: string;
  totalAmount: number;
  createdAt: string;
}

interface InventoryStock {
  productId: number;
  sku: string;
  productName: string;
  stockQuantity: number;
  minimumStockLevel: number;
  lowStock: boolean;
}

interface Invoice {
  id: number;
  invoiceNumber: string;
  customerName: string;
  status: string;
  totalAmount: number;
  amountPaid: number;
  balanceDue: number;
  dueDate: string;
  createdAt: string;
}

interface Payment {
  id: number;
  invoiceNumber: string;
  paymentReference: string;
  amount: number;
  refundedAmount: number;
  netAmount: number;
  method: string;
  status: string;
  receivedAt: string;
}

interface DashboardStat {
  label: string;
  value: string;
  icon: string;
  note: string;
}

@Component({
  selector: 'app-dashboard',
  standalone: true,
 imports: [CurrencyPipe, DatePipe, RouterLink],
  templateUrl: './dashboard.html',
  styleUrl: './dashboard.scss'
})
export class Dashboard implements OnInit {
  private api = inject(Api);

  private cdr = inject(ChangeDetectorRef);

  loading = true;
  loadError = '';

  userRole = '';
  dashboardTitle = 'Business Overview';
  dashboardDescription = 'Your business activity at a glance.';

  stats: DashboardStat[] = [];

  recentSales: SalesOrder[] = [];
  lowStockProducts: InventoryStock[] = [];
  outstandingInvoices: Invoice[] = [];
  recentPayments: Payment[] = [];

  totalCustomers = 0;
  totalProducts = 0;
  totalInvoices = 0;
  totalPayments = 0;
  dailyCollections = 0;
  outstandingBalance = 0;

  ngOnInit(): void {
    const storedUser = sessionStorage.getItem('esms_user');

    if (storedUser) {
      try {
        const user = JSON.parse(storedUser);
        this.userRole = user.roles?.[0] || '';
      } catch {
        this.userRole = '';
      }
    }

    this.configureDashboard();
    this.loadDashboard();
  }

  private configureDashboard(): void {
    const configurations: Record<string, {
      title: string;
      description: string;
    }> = {
      SUPER_ADMIN: {
        title: 'Executive Dashboard',
        description: 'Complete business and system performance overview.'
      },
      SALES_MANAGER: {
        title: 'Sales Management Dashboard',
        description: 'Monitor sales operations, customers and business performance.'
      },
      SALES_REPRESENTATIVE: {
        title: 'My Sales Dashboard',
        description: 'Manage your sales activity, customers and orders.'
      },
      CASHIER: {
        title: 'Cashier Dashboard',
        description: 'Monitor invoices, payments and daily collections.'
      }
    };

    const configuration = configurations[this.userRole];

    this.dashboardTitle = configuration?.title || 'Business Overview';
    this.dashboardDescription =
      configuration?.description || 'Your business activity at a glance.';
  }

  private extractArray<T>(
    response: T[] | ApiEnvelope<T[]> | null | undefined
  ): T[] {
    if (Array.isArray(response)) {
      return response;
    }

    const envelope = response as ApiEnvelope<T[]> | null;

    return Array.isArray(envelope?.data) ? envelope.data : [];
  }

  private request<T>(
    endpoint: string,
    failedRequests: string[]
  ): Observable<T> {
    return this.api.get<T>(endpoint).pipe(
      timeout({ first: 15000 }),
      catchError(error => {
        console.error(`Dashboard request failed: ${endpoint}`, error);
        failedRequests.push(endpoint);
        return of([] as T);
      })
    );
  }

  loadDashboard(): void {
    this.loading = true;
    this.loadError = '';

    const failedRequests: string[] = [];
    const requests: Record<string, Observable<unknown>> = {};

    // Super Admin, Sales Manager and Sales Representative
    // have permission to view sales.
    if ([
      'SUPER_ADMIN',
      'SALES_MANAGER',
      'SALES_REPRESENTATIVE',
      'CASHIER'
    ].includes(this.userRole)) {
      requests['sales'] = this.request('/sales', failedRequests);
    }

    // Customer access is available to all four roles.
    requests['customers'] = this.request('/customers', failedRequests);

    // Product access is not available to Cashiers.
    if ([
      'SUPER_ADMIN',
      'SALES_MANAGER',
      'SALES_REPRESENTATIVE'
    ].includes(this.userRole)) {
      requests['products'] = this.request('/products', failedRequests);
      requests['lowStock'] = this.request(
        '/inventory/low-stock',
        failedRequests
      );
    }

    // All four roles can view invoices.
    requests['invoices'] = this.request('/invoices', failedRequests);

    // Cashier, Sales Manager and Super Admin can view payments.
    // Sales Representatives cannot.
    if ([
      'SUPER_ADMIN',
      'SALES_MANAGER',
      'CASHIER'
    ].includes(this.userRole)) {
      requests['payments'] = this.request('/payments', failedRequests);
    }

forkJoin(requests)
 .pipe(finalize(() => {
  this.loading = false;
  this.cdr.detectChanges();
}))
      .subscribe({
        next: result => {

          const customers = this.extractArray<Customer>(
            result['customers'] as Customer[] | ApiEnvelope<Customer[]>
          );

          const products = this.extractArray<Product>(
            result['products'] as Product[] | ApiEnvelope<Product[]>
          );

          const sales = this.extractArray<SalesOrder>(
            result['sales'] as SalesOrder[] | ApiEnvelope<SalesOrder[]>
          );

          const inventory = this.extractArray<InventoryStock>(
            result['lowStock'] as InventoryStock[] |
              ApiEnvelope<InventoryStock[]>
          );

          const invoices = this.extractArray<Invoice>(
            result['invoices'] as Invoice[] | ApiEnvelope<Invoice[]>
          );

          const payments = this.extractArray<Payment>(
            result['payments'] as Payment[] | ApiEnvelope<Payment[]>
          );
          

          this.totalCustomers = customers.length;
          this.totalProducts = products.length;
          this.totalInvoices = invoices.length;
          this.totalPayments = payments.length;

          this.recentSales = [...sales]
            .sort((a, b) =>
              new Date(b.createdAt).getTime() -
              new Date(a.createdAt).getTime()
            )
            .slice(0, 5);

          this.lowStockProducts = inventory.filter(
            product => product.lowStock
          );

          this.outstandingInvoices = invoices
            .filter(invoice => Number(invoice.balanceDue) > 0)
            .sort((a, b) =>
              Number(b.balanceDue) - Number(a.balanceDue)
            )
            .slice(0, 5);

          this.recentPayments = [...payments]
            .sort((a, b) =>
              new Date(b.receivedAt).getTime() -
              new Date(a.receivedAt).getTime()
            )
            .slice(0, 5);

          this.outstandingBalance = invoices.reduce(
            (total, invoice) =>
              total + Number(invoice.balanceDue || 0),
            0
          );

          const today = new Date().toDateString();

          this.dailyCollections = payments
            .filter(payment =>
              payment.receivedAt &&
              new Date(payment.receivedAt).toDateString() === today
            )
            .reduce(
              (total, payment) =>
                total + Number(
                  payment.netAmount ?? payment.amount ?? 0
                ),
              0
            );

          this.buildStats(sales, invoices, payments);

          if (failedRequests.length) {
            this.loadError =
              'Some dashboard information could not be loaded. ' +
              'You can refresh to try again.';
          }
        },
        error: error => {
          console.error('Dashboard loading failed:', error);
          this.loadError =
            'Unable to load dashboard data. Please refresh and try again.';
        }
      });
  }

  private buildStats(
    sales: SalesOrder[],
    invoices: Invoice[],
    payments: Payment[]
  ): void {
    const totalRevenue = sales.reduce(
      (total, order) => total + Number(order.totalAmount || 0),
      0
    );

    const paymentRevenue = payments.reduce(
      (total, payment) =>
        total + Number(payment.netAmount ?? payment.amount ?? 0),
      0
    );

    switch (this.userRole) {
      case 'SUPER_ADMIN':
        this.stats = [
          {
            label: 'Total Customers',
            value: String(this.totalCustomers),
            icon: '♙',
            note: 'Registered customers'
          },
          {
            label: 'Total Products',
            value: String(this.totalProducts),
            icon: '▤',
            note: 'Products in catalogue'
          },
          {
            label: 'Total Sales',
            value: String(sales.length),
            icon: '🛒',
            note: 'Sales orders'
          },
          {
            label: 'Sales Revenue',
            value: this.formatCurrency(totalRevenue),
            icon: '₦',
            note: 'Value of sales orders'
          }
        ];
        break;

      case 'SALES_MANAGER':
        this.stats = [
          {
            label: 'Total Sales',
            value: String(sales.length),
            icon: '🛒',
            note: 'Sales orders'
          },
          {
            label: 'Sales Revenue',
            value: this.formatCurrency(totalRevenue),
            icon: '₦',
            note: 'Value of sales orders'
          },
          {
            label: 'Customers',
            value: String(this.totalCustomers),
            icon: '♙',
            note: 'Registered customers'
          },
          {
            label: 'Products',
            value: String(this.totalProducts),
            icon: '▤',
            note: 'Available catalogue'
          }
        ];
        break;

      case 'SALES_REPRESENTATIVE':
        this.stats = [
          {
            label: 'Sales Orders',
            value: String(sales.length),
            icon: '🛒',
            note: 'Orders visible to your account'
          },
          {
            label: 'Sales Value',
            value: this.formatCurrency(totalRevenue),
            icon: '₦',
            note: 'Value of visible orders'
          },
          {
            label: 'Customers',
            value: String(this.totalCustomers),
            icon: '♙',
            note: 'Registered customers'
          },
          {
            label: 'Outstanding Invoices',
            value: String(
              invoices.filter(invoice =>
                Number(invoice.balanceDue) > 0
              ).length
            ),
            icon: '▧',
            note: 'Invoices with a balance due'
          }
        ];
        break;

      case 'CASHIER':
        this.stats = [
          {
            label: 'Outstanding Balance',
            value: this.formatCurrency(this.outstandingBalance),
            icon: '₦',
            note: 'Unpaid invoice balances'
          },
          {
            label: 'Collected Today',
            value: this.formatCurrency(this.dailyCollections),
            icon: '✓',
            note: 'Net payments received today'
          },
          {
            label: 'Total Invoices',
            value: String(this.totalInvoices),
            icon: '▧',
            note: 'Invoices available'
          },
          {
            label: 'Payment Transactions',
            value: String(this.totalPayments),
            icon: '⇄',
            note: 'Payment records'
          }
        ];
        break;

      default:
        this.stats = [
          {
            label: 'Customers',
            value: String(this.totalCustomers),
            icon: '♙',
            note: 'Registered customers'
          },
          {
            label: 'Invoices',
            value: String(this.totalInvoices),
            icon: '▧',
            note: 'Available invoices'
          },
          {
            label: 'Payments',
            value: String(this.totalPayments),
            icon: '₦',
            note: 'Payment records'
          },
          {
            label: 'Payment Value',
            value: this.formatCurrency(paymentRevenue),
            icon: '✓',
            note: 'Net recorded payments'
          }
        ];
    }
  }

  private formatCurrency(value: number): string {
    return new Intl.NumberFormat('en-NG', {
      style: 'currency',
      currency: 'NGN',
      maximumFractionDigits: 0
    }).format(value);
  }
}
