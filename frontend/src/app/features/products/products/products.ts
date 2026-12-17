import { Component, OnInit, inject, ChangeDetectorRef } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Api } from '../../../core/services/api';

interface ApiEnvelope<T> {
  data: T;
  message?: string;
}

interface Category {
  id: number;
  name: string;
  description?: string;
  active: boolean;
}

interface Product {
  id: number;
  sku: string;
  name: string;
  description?: string;
  categoryId: number;
  categoryName: string;
  costPrice: number;
  sellingPrice: number;
  stockQuantity: number;
  minimumStockLevel: number;
  active: boolean;
}

interface ProductRequest {
  sku: string;
  name: string;
  description: string;
  categoryId: number;
  costPrice: number;
  sellingPrice: number;
  minimumStockLevel: number;
  active: boolean;
}

@Component({
  selector: 'app-products',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './products.html',
  styleUrl: './products.scss'
})
export class Products implements OnInit {
private api = inject(Api);
private cdr = inject(ChangeDetectorRef);

  products: Product[] = [];
  categories: Category[] = [];
  filteredProducts: Product[] = [];

  searchTerm = '';
  loading = false;
  saving = false;
  showForm = false;
  editingId: number | null = null;
  errorMessage = '';
  successMessage = '';

  form: ProductRequest = this.emptyForm();

  get activeCount(): number {
    return this.products.filter(product => product.active).length;
  }

  get lowStockCount(): number {
    return this.products.filter(
      product => product.stockQuantity <= product.minimumStockLevel
    ).length;
  }
  ngOnInit(): void {
    this.loadCategories();
    this.loadProducts();
  }

  private emptyForm(): ProductRequest {
    return {
      sku: '',
      name: '',
      description: '',
      categoryId: 0,
      costPrice: 0,
      sellingPrice: 0,
      minimumStockLevel: 0,
      active: true
    };
  }

  loadProducts(): void {
  this.loading = true;
  this.errorMessage = '';
  this.cdr.detectChanges();

  this.api.get<ApiEnvelope<Product[]>>('/products').subscribe({
    next: response => {
      this.products = response.data ?? [];
      this.applySearch();
      this.loading = false;
      this.cdr.detectChanges();
    },
    error: error => {
      this.errorMessage = error.error?.message ||
        'Unable to load products. Please log in again if your session has expired.';
      this.loading = false;
      this.cdr.detectChanges();
    }
  });
}

loadCategories(): void {
  this.api.get<ApiEnvelope<Category[]>>('/categories').subscribe({
    next: response => {
      this.categories = (response.data ?? [])
        .filter(category => category.active);
      this.cdr.detectChanges();
    },
    error: () => {
      this.errorMessage = 'Unable to load categories. Please refresh the page.';
      this.cdr.detectChanges();
    }
  });
}

  applySearch(): void {
    const term = this.searchTerm.trim().toLowerCase();

    this.filteredProducts = this.products.filter(product =>
      product.name.toLowerCase().includes(term) ||
      product.sku.toLowerCase().includes(term) ||
      (product.categoryName || '').toLowerCase().includes(term)
    );
  }

  openAddForm(): void {
    this.editingId = null;
    this.form = this.emptyForm();
    this.errorMessage = '';
    this.successMessage = '';
    this.showForm = true;
  }

  openEditForm(product: Product): void {
    this.editingId = product.id;
    this.form = {
      sku: product.sku,
      name: product.name,
      description: product.description || '',
      categoryId: product.categoryId,
      costPrice: product.costPrice,
      sellingPrice: product.sellingPrice,
      minimumStockLevel: product.minimumStockLevel,
      active: product.active
    };
    this.errorMessage = '';
    this.successMessage = '';
    this.showForm = true;
  }

  closeForm(): void {
    this.showForm = false;
    this.editingId = null;
    this.form = this.emptyForm();
  }

  saveProduct(): void {
    this.errorMessage = '';
    this.successMessage = '';

    if (!this.form.sku.trim() || !this.form.name.trim() ||
        !this.form.categoryId || this.form.costPrice < 0 ||
        this.form.sellingPrice < 0 || this.form.minimumStockLevel < 0) {
      this.errorMessage = 'Please complete all required fields with valid values.';
      return;
    }

    this.saving = true;
    const request = this.editingId
      ? this.api.put<ApiEnvelope<Product>>(`/products/${this.editingId}`, this.form)
      : this.api.post<ApiEnvelope<Product>>('/products', this.form);

    request.subscribe({
      next: response => {
        this.successMessage = response.message ||
          (this.editingId ? 'Product updated successfully.' : 'Product created successfully.');
        this.saving = false;
        this.closeForm();
        this.loadProducts();
      },
      error: error => {
        this.errorMessage = error.error?.message || 'Unable to save product. Please check the details and try again.';
        this.saving = false;
      }
    });
  }

  deleteProduct(product: Product): void {
    const confirmed = window.confirm(
      `Are you sure you want to delete "${product.name}"?`
    );

    if (!confirmed) return;

    this.errorMessage = '';
    this.successMessage = '';

    this.api.delete<ApiEnvelope<void>>(`/products/${product.id}`).subscribe({
      next: response => {
        this.successMessage = response.message || 'Product deleted successfully.';
        this.loadProducts();
      },
      error: error => {
        this.errorMessage = error.error?.message ||
          'Unable to delete this product. It may be linked to existing sales or purchases.';
      }
    });
  }
}


