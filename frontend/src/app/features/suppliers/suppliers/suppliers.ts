import { CommonModule } from '@angular/common';
import { Component, OnInit, inject, ChangeDetectorRef } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Api } from '../../../core/services/api';

interface ApiResponse<T> {
  success: boolean;
  message: string;
  data: T;
  timestamp: string;
}

interface Supplier {
  id: number;
  supplierCode: string;
  supplierName: string;
  contactPerson: string;
  email: string;
  phone: string;
  address: string;
  taxNumber: string;
  notes: string;
  active: boolean;
  createdAt: string;
  updatedAt: string;
}

@Component({
  selector: 'app-suppliers',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './suppliers.html',
  styleUrl: './suppliers.scss'
})
export class Suppliers implements OnInit {
private api = inject(Api);
private cdr = inject(ChangeDetectorRef);

  suppliers: Supplier[] = [];
  loading = false;
  saving = false;
  errorMessage = '';
  successMessage = '';

  searchTerm = '';
  statusFilter = 'ALL';

  showFormModal = false;
  showDetailsModal = false;
  editingSupplier = false;
  selectedSupplier: Supplier | null = null;

  form = this.emptyForm();

  private emptyForm() {
    return {
      supplierName: '',
      contactPerson: '',
      email: '',
      phone: '',
      address: '',
      taxNumber: '',
      notes: '',
      active: true
    };
  }

  ngOnInit(): void {
    this.loadSuppliers();
  }

  private extractData<T>(response: ApiResponse<T> | T): T {
    if (response && typeof response === 'object' && 'data' in response) {
      return (response as ApiResponse<T>).data;
    }
    return response as T;
  }

  loadSuppliers(): void {
  this.loading = true;
  this.errorMessage = '';
  this.cdr.detectChanges();

  this.api.get<ApiResponse<Supplier[]> | Supplier[]>('/suppliers').subscribe({
    next: response => {
      this.suppliers = this.extractData(response) ?? [];
      this.loading = false;
      this.cdr.detectChanges();
    },
    error: error => {
      this.loading = false;
      this.errorMessage =
        error?.error?.message ||
        'Unable to load suppliers. Please check your login and try again.';
      this.cdr.detectChanges();
    }
  });
}
  get filteredSuppliers(): Supplier[] {
    const term = this.searchTerm.trim().toLowerCase();

    return this.suppliers.filter(supplier => {
      const matchesSearch =
        !term ||
        (supplier.supplierName ?? '').toLowerCase().includes(term) ||
        (supplier.supplierCode ?? '').toLowerCase().includes(term) ||
        (supplier.contactPerson ?? '').toLowerCase().includes(term) ||
        (supplier.email ?? '').toLowerCase().includes(term) ||
        (supplier.phone ?? '').toLowerCase().includes(term);

      const matchesStatus =
        this.statusFilter === 'ALL' ||
        (this.statusFilter === 'ACTIVE' && supplier.active) ||
        (this.statusFilter === 'INACTIVE' && !supplier.active);

      return matchesSearch && matchesStatus;
    });
  }

  get activeCount(): number {
    return this.suppliers.filter(supplier => supplier.active).length;
  }

  get inactiveCount(): number {
    return this.suppliers.filter(supplier => !supplier.active).length;
  }

  openCreateModal(): void {
    this.editingSupplier = false;
    this.selectedSupplier = null;
    this.form = this.emptyForm();
    this.errorMessage = '';
    this.showFormModal = true;
  }

  openEditModal(supplier: Supplier): void {
    this.editingSupplier = true;
    this.selectedSupplier = supplier;
    this.form = {
      supplierName: supplier.supplierName ?? '',
      contactPerson: supplier.contactPerson ?? '',
      email: supplier.email ?? '',
      phone: supplier.phone ?? '',
      address: supplier.address ?? '',
      taxNumber: supplier.taxNumber ?? '',
      notes: supplier.notes ?? '',
      active: supplier.active
    };
    this.errorMessage = '';
    this.showFormModal = true;
  }

  saveSupplier(): void {
    if (!this.form.supplierName.trim()) {
      this.errorMessage = 'Supplier name is required.';
      return;
    }

    const payload = {
      supplierName: this.form.supplierName.trim(),
      contactPerson: this.form.contactPerson.trim() || null,
      email: this.form.email.trim() || null,
      phone: this.form.phone.trim() || null,
      address: this.form.address.trim() || null,
      taxNumber: this.form.taxNumber.trim() || null,
      notes: this.form.notes.trim() || null,
      active: this.form.active
    };

    this.saving = true;
    this.errorMessage = '';

    const request = this.editingSupplier && this.selectedSupplier
      ? this.api.put<ApiResponse<Supplier> | Supplier>(
          `/suppliers/${this.selectedSupplier.id}`, payload)
      : this.api.post<ApiResponse<Supplier> | Supplier>('/suppliers', payload);

    request.subscribe({
      next: response => {
        this.saving = false;
        this.showFormModal = false;
        this.successMessage = this.editingSupplier
          ? 'Supplier updated successfully.'
          : 'Supplier created successfully.';
        this.loadSuppliers();
      },
      error: error => {
        this.saving = false;
        this.errorMessage =
          error?.error?.message || 'Unable to save supplier. Check the information and try again.';
      }
    });
  }

  viewSupplier(supplier: Supplier): void {
    this.selectedSupplier = supplier;
    this.showDetailsModal = true;
  }

  toggleStatus(supplier: Supplier): void {
    const action = supplier.active ? 'deactivate' : 'activate';

    if (!confirm(`Are you sure you want to ${action} ${supplier.supplierName}?`)) {
      return;
    }

    this.api.patch<ApiResponse<Supplier> | Supplier>(
      `/suppliers/${supplier.id}/status?active=${!supplier.active}`
    ).subscribe({
      next: () => {
        this.successMessage = `Supplier ${action}d successfully.`;
        this.loadSuppliers();
      },
      error: error => {
        this.errorMessage = error?.error?.message || `Unable to ${action} supplier.`;
      }
    });
  }

  deleteSupplier(supplier: Supplier): void {
    if (!confirm(
      `Delete supplier "${supplier.supplierName}" (${supplier.supplierCode})? This action cannot be undone.`
    )) {
      return;
    }

    this.api.delete<ApiResponse<void>>(`/suppliers/${supplier.id}`).subscribe({
      next: () => {
        this.showDetailsModal = false;
        this.successMessage = 'Supplier deleted successfully.';
        this.loadSuppliers();
      },
      error: error => {
        this.errorMessage =
          error?.error?.message || 'Unable to delete supplier. It may be linked to existing purchases.';
      }
    });
  }

  closeModals(): void {
    this.showFormModal = false;
    this.showDetailsModal = false;
    this.errorMessage = '';
  }

  clearMessages(): void {
    this.errorMessage = '';
    this.successMessage = '';
  }
}
