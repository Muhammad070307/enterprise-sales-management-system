import { Component, OnInit, inject, ChangeDetectorRef } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Api } from '../../../core/services/api';

interface ApiEnvelope<T> {
  data: T;
  message?: string;
}

interface InventoryStock {
  productId: number;
  sku: string;
  productName: string;
  stockQuantity: number;
  minimumStockLevel: number;
  lowStock: boolean;
}

interface Product {
  id: number;
  sku: string;
  name: string;
  active: boolean;
}

interface InventoryMovement {
  id: number;
  productId: number;
  productSku: string;
  productName: string;
  movementType: 'STOCK_IN' | 'STOCK_OUT' | 'ADJUSTMENT';
  previousQuantity: number;
  quantityChange: number;
  newQuantity: number;
  reason: string;
  reference?: string;
  performedBy?: string;
  createdAt: string;
}

@Component({
  selector: 'app-inventory',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './inventory.html',
  styleUrl: './inventory.scss'
})
export class Inventory implements OnInit {
 private api = inject(Api);
private cdr = inject(ChangeDetectorRef);

  stock: InventoryStock[] = [];
  lowStockItems: InventoryStock[] = [];
  products: Product[] = [];
  movements: InventoryMovement[] = [];

  loading = false;
  saving = false;
  historyLoading = false;

  errorMessage = '';
  successMessage = '';

  searchTerm = '';
  filter = 'ALL';

  showMovementModal = false;
  showHistoryModal = false;

  movementType: 'STOCK_IN' | 'STOCK_OUT' | 'ADJUSTMENT' = 'STOCK_IN';

  form = {
    productId: null as number | null,
    quantity: 1,
    newStockQuantity: 0,
    reason: '',
    reference: ''
  };

  selectedProduct: InventoryStock | null = null;

  ngOnInit(): void {
    this.loadStock();
    this.loadProducts();
  }

  loadStock(): void {
  this.loading = true;
  this.errorMessage = '';
  this.cdr.detectChanges();

  this.api.get<InventoryStock[]>('/inventory').subscribe({
    next: response => {
      this.stock = response ?? [];
      this.lowStockItems = this.stock.filter(item => item.lowStock);
      this.loading = false;
      this.cdr.detectChanges();
    },
    error: error => {
      this.loading = false;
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

  get filteredStock(): InventoryStock[] {
    const term = this.searchTerm.trim().toLowerCase();

    return this.stock.filter(item => {
      const matchesSearch =
        !term ||
        item.productName.toLowerCase().includes(term) ||
        item.sku.toLowerCase().includes(term);

      const matchesFilter =
        this.filter === 'ALL' ||
        (this.filter === 'LOW' && item.lowStock) ||
        (this.filter === 'HEALTHY' && !item.lowStock);

      return matchesSearch && matchesFilter;
    });
  }

  get totalProducts(): number {
    return this.stock.length;
  }

  get lowStockCount(): number {
    return this.lowStockItems.length;
  }

  get healthyStockCount(): number {
    return this.stock.filter(item => !item.lowStock).length;
  }

  openMovement(type: 'STOCK_IN' | 'STOCK_OUT' | 'ADJUSTMENT', product?: InventoryStock): void {
    this.errorMessage = '';
    this.successMessage = '';
    this.movementType = type;

    this.form = {
      productId: product?.productId ?? null,
      quantity: 1,
      newStockQuantity: product?.stockQuantity ?? 0,
      reason: '',
      reference: ''
    };

    this.showMovementModal = true;
  }

  closeMovement(): void {
    this.showMovementModal = false;
  }

  submitMovement(): void {
    this.errorMessage = '';
    this.successMessage = '';

    if (!this.form.productId) {
      this.errorMessage = 'Please select a product.';
      return;
    }

    if (!this.form.reason.trim()) {
      this.errorMessage = 'Please enter a reason for this transaction.';
      return;
    }

    if (this.movementType !== 'ADJUSTMENT' &&
        (!Number.isInteger(Number(this.form.quantity)) || this.form.quantity < 1)) {
      this.errorMessage = 'Quantity must be at least 1.';
      return;
    }

    if (this.movementType === 'ADJUSTMENT' &&
        (!Number.isInteger(Number(this.form.newStockQuantity)) || this.form.newStockQuantity < 0)) {
      this.errorMessage = 'New stock quantity cannot be negative.';
      return;
    }

    const endpoint =
      this.movementType === 'STOCK_IN' ? '/inventory/stock-in' :
      this.movementType === 'STOCK_OUT' ? '/inventory/stock-out' :
      '/inventory/adjust';

    const payload = this.movementType === 'ADJUSTMENT'
      ? {
          productId: Number(this.form.productId),
          newStockQuantity: Number(this.form.newStockQuantity),
          reason: this.form.reason.trim(),
          reference: this.form.reference.trim() || null
        }
      : {
          productId: Number(this.form.productId),
          quantity: Number(this.form.quantity),
          reason: this.form.reason.trim(),
          reference: this.form.reference.trim() || null
        };

    const actionName =
      this.movementType === 'STOCK_IN' ? 'Stock-in' :
      this.movementType === 'STOCK_OUT' ? 'Stock-out' :
      'Stock adjustment';

    if (!window.confirm(`Submit this ${actionName.toLowerCase()} transaction? This will change inventory quantities.`)) {
      return;
    }

    this.saving = true;

    this.api.post<InventoryMovement>(endpoint, payload).subscribe({
      next: () => {
        this.saving = false;
        this.showMovementModal = false;
        this.successMessage = `${actionName} recorded successfully.`;
        this.loadStock();
      },
      error: error => {
        this.saving = false;
        this.errorMessage = this.getError(error);
      }
    });
  }

  viewHistory(product: InventoryStock): void {
    this.selectedProduct = product;
    this.movements = [];
    this.historyLoading = true;
    this.showHistoryModal = true;

    this.api.get<InventoryMovement[]>(
      `/inventory/products/${product.productId}/movements`
    ).subscribe({
      next: response => {
        this.movements = response ?? [];
        this.historyLoading = false;
      },
      error: error => {
        this.historyLoading = false;
        this.errorMessage = this.getError(error);
      }
    });
  }

  closeHistory(): void {
    this.showHistoryModal = false;
    this.selectedProduct = null;
    this.movements = [];
  }

  movementLabel(type: string): string {
    return type.replaceAll('_', ' ');
  }

  movementClass(type: string): string {
    return type.toLowerCase().replace('_', '-');
  }

  private getError(error: any): string {
    return error?.error?.message ||
      error?.error?.error ||
      error?.message ||
      'Something went wrong. Please try again.';
  }
}
