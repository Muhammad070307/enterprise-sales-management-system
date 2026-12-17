import { CommonModule } from '@angular/common';
import { Component, OnInit, inject, ChangeDetectorRef } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Api } from '../../../core/services/api';

interface ApiResponse<T> {
  success: boolean;
  message: string;
  data: T;
  timestamp?: string;
}

interface Supplier {
  id: number;
  supplierCode: string;
  supplierName: string;
  active: boolean;
}

interface Product {
  id: number;
  sku: string;
  name: string;
  costPrice: number;
  active: boolean;
}

interface PurchaseItem {
  id: number;
  productId: number;
  sku: string;
  productName: string;
  quantity: number;
  receivedQuantity: number;
  remainingQuantity: number;
  unitCost: number;
  lineTotal: number;
}

interface PurchaseOrder {
  id: number;
  orderNumber: string;
  supplierId: number;
  supplierCode: string;
  supplierName: string;
  status: string;
  totalAmount: number;
  notes: string;
  createdBy: string;
  approvedBy: string;
  approvedAt: string;
  createdAt: string;
  updatedAt: string;
  items: PurchaseItem[];
}

interface PurchaseLineForm {
  productId: number;
  quantity: number;
  unitCost: number;
}

@Component({
  selector: 'app-purchases',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './purchases.html',
  styleUrl: './purchases.scss'
})
export class Purchases implements OnInit {
  private api = inject(Api);
  private cdr = inject(ChangeDetectorRef);
  purchases: PurchaseOrder[] = [];
  suppliers: Supplier[] = [];
  products: Product[] = [];

  loading = false;
  saving = false;
  errorMessage = '';
  successMessage = '';

  searchTerm = '';
  statusFilter = 'ALL';

  showCreateModal = false;
  showDetailsModal = false;
  showReceiveModal = false;

  selectedPurchase: PurchaseOrder | null = null;

  form = this.emptyForm();
  receiptItems: { purchaseOrderItemId: number; productName: string; remaining: number; quantity: number }[] = [];

  private emptyForm() {
    return {
      supplierId: 0,
      notes: '',
      items: [{ productId: 0, quantity: 1, unitCost: 0 }] as PurchaseLineForm[]
    };
  }

  ngOnInit(): void {
    this.loadPurchases();
    this.loadSuppliers();
    this.loadProducts();
  }

  private extractData<T>(response: ApiResponse<T> | T): T {
    if (response && typeof response === 'object' && 'data' in response) {
      return (response as ApiResponse<T>).data;
    }
    return response as T;
  }

  loadPurchases(): void {
  this.loading = true;
  this.errorMessage = '';
  this.cdr.detectChanges();

  this.api.get<ApiResponse<PurchaseOrder[]> | PurchaseOrder[]>('/purchases')
    .subscribe({
      next: response => {
        this.purchases = this.extractData(response) ?? [];
        this.loading = false;
        this.cdr.detectChanges();
      },
      error: error => {
        this.loading = false;
        this.errorMessage = error?.error?.message ||
          'Unable to load purchase orders. Check your login and permissions.';
        this.cdr.detectChanges();
      }
    });
}

  loadSuppliers(): void {
    this.api.get<ApiResponse<Supplier[]> | Supplier[]>('/suppliers')
      .subscribe({
        next: response => {
          this.suppliers = (this.extractData(response) ?? [])
            .filter(supplier => supplier.active);
        },
        error: () => {
          this.errorMessage = 'Unable to load suppliers. Please refresh the page.';
        }
      });
  }

  loadProducts(): void {
    this.api.get<ApiResponse<Product[]> | Product[]>('/products')
      .subscribe({
        next: response => {
          this.products = (this.extractData(response) ?? [])
            .filter(product => product.active);
        },
        error: () => {
          this.errorMessage = 'Unable to load products. Please refresh the page.';
        }
      });
  }

  get filteredPurchases(): PurchaseOrder[] {
    const term = this.searchTerm.trim().toLowerCase();

    return this.purchases.filter(order => {
      const matchesSearch =
        !term ||
        (order.orderNumber ?? '').toLowerCase().includes(term) ||
        (order.supplierName ?? '').toLowerCase().includes(term) ||
        (order.supplierCode ?? '').toLowerCase().includes(term);

      const matchesStatus =
        this.statusFilter === 'ALL' || order.status === this.statusFilter;

      return matchesSearch && matchesStatus;
    });
  }

  get totalOrders(): number {
    return this.purchases.length;
  }

  get pendingOrders(): number {
    return this.purchases.filter(order => order.status === 'PENDING_APPROVAL').length;
  }

  get receivedOrders(): number {
    return this.purchases.filter(order => order.status === 'RECEIVED').length;
  }

  get totalValue(): number {
    return this.purchases.reduce((sum, order) => sum + Number(order.totalAmount || 0), 0);
  }

  get estimatedTotal(): number {
    return this.form.items.reduce(
      (sum, item) => sum + Number(item.quantity || 0) * Number(item.unitCost || 0), 0
    );
  }

  addItem(): void {
    this.form.items.push({ productId: 0, quantity: 1, unitCost: 0 });
  }

  removeItem(index: number): void {
    if (this.form.items.length > 1) {
      this.form.items.splice(index, 1);
    }
  }

  onProductChange(item: PurchaseLineForm): void {
    const product = this.products.find(p => p.id === Number(item.productId));
    if (product) {
      item.unitCost = Number(product.costPrice || 0);
    }
  }

  openCreateModal(): void {
    this.form = this.emptyForm();
    this.errorMessage = '';
    this.showCreateModal = true;
  }

  closeCreateModal(): void {
    this.showCreateModal = false;
    this.form = this.emptyForm();
  }

  createPurchase(): void {
    this.errorMessage = '';

    if (!this.form.supplierId) {
      this.errorMessage = 'Please select a supplier.';
      return;
    }

    if (!this.form.items.length || this.form.items.some(item =>
      !item.productId || item.quantity < 1 || item.unitCost <= 0
    )) {
      this.errorMessage = 'Select a product and enter a valid quantity and unit cost for every item.';
      return;
    }

    const payload = {
      supplierId: Number(this.form.supplierId),
      notes: this.form.notes.trim() || null,
      items: this.form.items.map(item => ({
        productId: Number(item.productId),
        quantity: Number(item.quantity),
        unitCost: Number(item.unitCost)
      }))
    };

    this.saving = true;

    this.api.post<ApiResponse<PurchaseOrder>>('/purchases', payload)
      .subscribe({
        next: response => {
          this.saving = false;
          this.showCreateModal = false;
          this.successMessage = response?.message || 'Purchase order created successfully.';
          this.form = this.emptyForm();
          this.loadPurchases();
        },
        error: error => {
          this.saving = false;
          this.errorMessage = error?.error?.message || 'Unable to create purchase order.';
        }
      });
  }

  viewPurchase(order: PurchaseOrder): void {
    this.errorMessage = '';
    this.api.get<ApiResponse<PurchaseOrder> | PurchaseOrder>(`/purchases/${order.id}`)
      .subscribe({
        next: response => {
          this.selectedPurchase = this.extractData(response);
          this.showDetailsModal = true;
        },
        error: error => {
          this.errorMessage = error?.error?.message || 'Unable to load purchase order details.';
        }
      });
  }

  private runAction(order: PurchaseOrder, action: string, success: string): void {
    this.errorMessage = '';
    this.successMessage = '';

    this.api.patch<ApiResponse<PurchaseOrder>>(
      `/purchases/${order.id}/${action}`
    ).subscribe({
      next: response => {
        this.successMessage = response?.message || success;
        this.showDetailsModal = false;
        this.selectedPurchase = null;
        this.loadPurchases();
      },
      error: error => {
        this.errorMessage = error?.error?.message ||
          `Unable to ${action.replace('-', ' ')} this purchase order.`;
      }
    });
  }

  submitPurchase(order: PurchaseOrder): void {
    if (!confirm(`Submit purchase order ${order.orderNumber} for approval?`)) return;
    this.runAction(order, 'submit', 'Purchase order submitted for approval.');
  }

  approvePurchase(order: PurchaseOrder): void {
    if (!confirm(`Approve purchase order ${order.orderNumber}?`)) return;
    this.runAction(order, 'approve', 'Purchase order approved.');
  }

  rejectPurchase(order: PurchaseOrder): void {
    if (!confirm(`Reject purchase order ${order.orderNumber}?`)) return;
    this.runAction(order, 'reject', 'Purchase order rejected.');
  }

  cancelPurchase(order: PurchaseOrder): void {
    if (!confirm(`Cancel purchase order ${order.orderNumber}? This cannot be undone.`)) return;
    this.runAction(order, 'cancel', 'Purchase order cancelled.');
  }

  openReceiveModal(order: PurchaseOrder): void {
    this.selectedPurchase = order;
    this.receiptItems = (order.items ?? [])
      .filter(item => item.remainingQuantity > 0)
      .map(item => ({
        purchaseOrderItemId: item.id,
        productName: item.productName,
        remaining: item.remainingQuantity,
        quantity: item.remainingQuantity
      }));

    if (!this.receiptItems.length) {
      this.errorMessage = 'There are no outstanding quantities to receive.';
      return;
    }

    this.errorMessage = '';
    this.showReceiveModal = true;
  }

  receiveGoods(): void {
    if (!this.selectedPurchase) return;

    if (!this.receiptItems.length || this.receiptItems.some(item =>
      item.quantity < 1 || item.quantity > item.remaining
    )) {
      this.errorMessage = 'Enter a quantity between 1 and the remaining quantity for each selected item.';
      return;
    }

    const items = this.receiptItems
      .filter(item => item.quantity > 0)
      .map(item => ({
        purchaseOrderItemId: item.purchaseOrderItemId,
        quantity: Number(item.quantity)
      }));

    if (!items.length) {
      this.errorMessage = 'Enter at least one quantity to receive.';
      return;
    }

    if (!confirm('Confirm receipt of these goods? This action will update product inventory.')) {
      return;
    }

    this.saving = true;
    this.errorMessage = '';

    this.api.post<ApiResponse<PurchaseOrder>>(
      `/purchases/${this.selectedPurchase.id}/receive`,
      { items }
    ).subscribe({
      next: response => {
        this.saving = false;
        this.showReceiveModal = false;
        this.showDetailsModal = false;
        this.successMessage = response?.message || 'Goods received successfully. Inventory updated.';
        this.selectedPurchase = null;
        this.loadPurchases();
      },
      error: error => {
        this.saving = false;
        this.errorMessage = error?.error?.message || 'Unable to receive goods.';
      }
    });
  }

  closeModals(): void {
    this.showCreateModal = false;
    this.showDetailsModal = false;
    this.showReceiveModal = false;
    this.errorMessage = '';
  }

  statusLabel(status: string): string {
    return (status || '').replaceAll('_', ' ');
  }

  clearMessages(): void {
    this.errorMessage = '';
    this.successMessage = '';
  }
}
