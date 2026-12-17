import { Component, OnInit, inject, ChangeDetectorRef } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Api } from '../../../core/services/api';

interface ApiEnvelope<T> {
  data: T;
  message?: string;
}

interface Customer {
  id: number;
  fullName: string;
  companyName?: string;
  active: boolean;
}

interface Product {
  id: number;
  sku: string;
  name: string;
  sellingPrice: number;
  stockQuantity: number;
  active: boolean;
}

interface SalesOrderItem {
  id?: number;
  productId: number;
  productSku: string;
  productName: string;
  unitPrice: number;
  quantity: number;
  lineTotal: number;
}

interface SalesOrder {
  id: number;
  orderNumber: string;
  customerId: number;
  customerName: string;
  status: string;
  subtotal: number;
  discountAmount: number;
  taxRate: number;
  taxAmount: number;
  totalAmount: number;
  notes?: string;
  items: SalesOrderItem[];
  createdAt: string;
  updatedAt: string;
}

interface OrderFormItem {
  productId: number | null;
  quantity: number;
}

@Component({
  selector: 'app-sales',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './sales.html',
  styleUrl: './sales.scss'
})
export class Sales implements OnInit {
private api = inject(Api);
private cdr = inject(ChangeDetectorRef);

  orders: SalesOrder[] = [];
  customers: Customer[] = [];
  products: Product[] = [];

  searchTerm = '';
  statusFilter = 'ALL';

  loading = false;
  saving = false;
  actionLoading = false;

  errorMessage = '';
  successMessage = '';

  showCreateModal = false;
  showDetailsModal = false;

  selectedOrder: SalesOrder | null = null;
  actionOrderId: number | null = null;

  form = {
    customerId: null as number | null,
    discountAmount: 0,
    taxRate: 7.5,
    notes: '',
    items: [
      { productId: null, quantity: 1 }
    ] as OrderFormItem[]
  };

  ngOnInit(): void {
    this.loadOrders();
    this.loadCustomers();
    this.loadProducts();
  }

  
loadOrders(): void {
  this.loading = true;
  this.errorMessage = '';
  this.cdr.detectChanges();

  this.api.get<SalesOrder[]>('/sales').subscribe({
    next: response => {
      this.orders = response ?? [];
      this.loading = false;
      this.cdr.detectChanges();
    },
    error: error => {
      this.errorMessage = this.getError(error);
      this.loading = false;
      this.cdr.detectChanges();
    }
  });
}

loadCustomers(): void {
  this.api.get<ApiEnvelope<Customer[]>>('/customers').subscribe({
    next: response => {
      this.customers = (response.data ?? [])
        .filter(customer => customer.active);
      this.cdr.detectChanges();
    },
    error: error => {
      this.errorMessage = this.getError(error);
      this.cdr.detectChanges();
    }
  });
}

loadProducts(): void {
  this.api.get<ApiEnvelope<Product[]>>('/products').subscribe({
    next: response => {
      this.products = (response.data ?? [])
        .filter(product => product.active);
      this.cdr.detectChanges();
    },
    error: error => {
      this.errorMessage = this.getError(error);
      this.cdr.detectChanges();
    }
  });
}

  get filteredOrders(): SalesOrder[] {
    const term = this.searchTerm.trim().toLowerCase();

    return this.orders.filter(order => {
      const matchesSearch =
        !term ||
        order.orderNumber?.toLowerCase().includes(term) ||
        order.customerName?.toLowerCase().includes(term) ||
        String(order.id).includes(term);

      const matchesStatus =
        this.statusFilter === 'ALL' ||
        order.status === this.statusFilter;

      return matchesSearch && matchesStatus;
    });
  }

  get totalSales(): number {
    return this.orders.length;
  }

  get draftCount(): number {
    return this.orders.filter(order => order.status === 'DRAFT').length;
  }

  get confirmedCount(): number {
    return this.orders.filter(order => order.status === 'CONFIRMED').length;
  }

  get completedCount(): number {
    return this.orders.filter(order => order.status === 'COMPLETED').length;
  }

  openCreateModal(): void {
    this.errorMessage = '';
    this.successMessage = '';
    this.resetForm();
    this.showCreateModal = true;
  }

  closeCreateModal(): void {
    this.showCreateModal = false;
  }

  resetForm(): void {
    this.form = {
      customerId: null,
      discountAmount: 0,
      taxRate: 7.5,
      notes: '',
      items: [{ productId: null, quantity: 1 }]
    };
  }

  addItem(): void {
    this.form.items.push({ productId: null, quantity: 1 });
  }

  removeItem(index: number): void {
    if (this.form.items.length > 1) {
      this.form.items.splice(index, 1);
    }
  }

  getProduct(productId: number | null): Product | undefined {
    return this.products.find(product => product.id === Number(productId));
  }

  getEstimatedSubtotal(): number {
    return this.form.items.reduce((total, item) => {
      const product = this.getProduct(item.productId);
      return total + (product ? product.sellingPrice * Number(item.quantity || 0) : 0);
    }, 0);
  }

  createOrder(): void {
    this.errorMessage = '';
    this.successMessage = '';

    if (!this.form.customerId) {
      this.errorMessage = 'Please select a customer.';
      return;
    }

    if (!this.form.items.length || this.form.items.some(
      item => !item.productId || Number(item.quantity) < 1
    )) {
      this.errorMessage = 'Select a product and enter a valid quantity for every item.';
      return;
    }

    const payload = {
      customerId: Number(this.form.customerId),
      items: this.form.items.map(item => ({
        productId: Number(item.productId),
        quantity: Number(item.quantity)
      })),
      discountAmount: Number(this.form.discountAmount || 0),
      taxRate: Number(this.form.taxRate || 0),
      notes: this.form.notes.trim() || null
    };

    this.saving = true;

    this.api.post<SalesOrder>('/sales', payload).subscribe({
      next: (order) => {
        this.saving = false;
        this.showCreateModal = false;
        this.successMessage = `Sales order ${order.orderNumber} created successfully.`;
        this.loadOrders();
      },
      error: (error) => {
        this.saving = false;
        this.errorMessage = this.getError(error);
      }
    });
  }

  openDetails(order: SalesOrder): void {
    this.errorMessage = '';

    this.api.get<SalesOrder>(`/sales/${order.id}`).subscribe({
      next: (response) => {
        this.selectedOrder = response;
        this.showDetailsModal = true;
      },
      error: (error) => {
        this.errorMessage = this.getError(error);
      }
    });
  }

  closeDetails(): void {
    this.showDetailsModal = false;
    this.selectedOrder = null;
  }

  confirmOrder(order: SalesOrder): void {
    if (!window.confirm(
      `Confirm ${order.orderNumber}?\n\nConfirming this order will deduct its items from inventory.`
    )) {
      return;
    }

    this.runOrderAction(order.id, 'confirm', 'Order confirmed successfully.');
  }

  completeOrder(order: SalesOrder): void {
    if (!window.confirm(`Mark ${order.orderNumber} as completed?`)) {
      return;
    }

    this.runOrderAction(order.id, 'complete', 'Order completed successfully.');
  }

  cancelOrder(order: SalesOrder): void {
    if (!window.confirm(
      `Cancel ${order.orderNumber}?\n\nThis action may restore inventory for a confirmed order.`
    )) {
      return;
    }

    this.runOrderAction(order.id, 'cancel', 'Order cancelled successfully.');
  }

  private runOrderAction(id: number, action: string, message: string): void {
    this.actionLoading = true;
    this.actionOrderId = id;
    this.errorMessage = '';
    this.successMessage = '';

    this.api.patch<SalesOrder>(`/sales/${id}/${action}`).subscribe({
      next: () => {
        this.actionLoading = false;
        this.actionOrderId = null;
        this.successMessage = message;
        this.loadOrders();

        if (this.selectedOrder?.id === id) {
          this.openDetails({ id } as SalesOrder);
        }
      },
      error: (error) => {
        this.actionLoading = false;
        this.actionOrderId = null;
        this.errorMessage = this.getError(error);
      }
    });
  }

  statusClass(status: string): string {
    return status.toLowerCase();
  }

  private getError(error: any): string {
    return error?.error?.message ||
      error?.error?.error ||
      error?.message ||
      'Something went wrong. Please try again.';
  }
}
