
import { Component, OnInit, inject, ChangeDetectorRef } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Api } from '../../../core/services/api';

interface Customer {
  id: number;
  fullName: string;
  companyName?: string;
  email?: string;
  phone?: string;
  address?: string;
  notes?: string;
  active: boolean;
  createdAt?: string;
}

interface ApiEnvelope<T> {
  data: T;
  message?: string;
}

@Component({
  selector: 'app-customers',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './customers.html',
  styleUrl: './customers.scss'
})
export class Customers implements OnInit {
private api = inject(Api);
private cdr = inject(ChangeDetectorRef);

  customers: Customer[] = [];
  selectedCustomer: Customer | null = null;

  loading = false;
  saving = false;
  showForm = false;

  searchTerm = '';
  editingId: number | null = null;

  errorMessage = '';
  successMessage = '';

  form = {
    fullName: '',
    companyName: '',
    email: '',
    phone: '',
    address: '',
    notes: '',
    active: true
  };

  ngOnInit(): void {
    this.loadCustomers();
  }

 loadCustomers(search = this.searchTerm): void {
  this.loading = true;
  this.errorMessage = '';
  this.cdr.detectChanges();

  const query = search.trim()
    ? `?search=${encodeURIComponent(search.trim())}`
    : '';

  this.api.get<ApiEnvelope<Customer[]>>(`/customers${query}`)
    .subscribe({
      next: response => {
        this.customers = response.data ?? [];
        this.loading = false;
        this.cdr.detectChanges();
      },
      error: error => {
        this.errorMessage =
          error.error?.message || 'Unable to load customers.';
        this.loading = false;
        this.cdr.detectChanges();
      }
    });
}

  searchCustomers(): void {
    this.loadCustomers();
  }

  openCreateForm(): void {
    this.resetForm();
    this.editingId = null;
    this.showForm = true;
    this.selectedCustomer = null;
  }

  editCustomer(customer: Customer): void {
    this.editingId = customer.id;

    this.form = {
      fullName: customer.fullName,
      companyName: customer.companyName || '',
      email: customer.email || '',
      phone: customer.phone || '',
      address: customer.address || '',
      notes: customer.notes || '',
      active: customer.active
    };

    this.selectedCustomer = null;
    this.showForm = true;
  }

  
saveCustomer(): void {
  if (!this.form.fullName.trim()) {
    this.errorMessage = 'Customer full name is required.';
    this.cdr.detectChanges();
    return;
  }

  this.saving = true;
  this.errorMessage = '';
  this.successMessage = '';
  this.cdr.detectChanges();

  const request = {
    ...this.form,
    fullName: this.form.fullName.trim()
  };

  const request$ = this.editingId
    ? this.api.put<ApiEnvelope<Customer>>(
        `/customers/${this.editingId}`, request)
    : this.api.post<ApiEnvelope<Customer>>('/customers', request);

  request$.subscribe({
    next: response => {
      this.saving = false;
      this.showForm = false;
      this.successMessage =
        response.message || 'Customer saved successfully.';

      this.resetForm();
      this.editingId = null;
      this.loadCustomers();
      this.cdr.detectChanges();
    },
    error: error => {
      this.saving = false;
      this.errorMessage =
        error.error?.message ||
        error.error?.detail ||
        'Unable to save customer.';

      this.cdr.detectChanges();
    }
  });
}

  viewCustomer(customer: Customer): void {
    this.api.get<ApiEnvelope<Customer>>(`/customers/${customer.id}`)
      .subscribe({
        next: response => {
          this.selectedCustomer = response.data;
          this.showForm = false;
          this.errorMessage = '';
        },
        error: error => {
          this.errorMessage =
            error.error?.message || 'Unable to load customer details.';
        }
      });
  }

  deleteCustomer(customer: Customer): void {
    const confirmed = window.confirm(
      `Are you sure you want to delete ${customer.fullName}?`
    );

    if (!confirmed) return;

    this.errorMessage = '';
    this.successMessage = '';

    this.api.delete<ApiEnvelope<void>>(`/customers/${customer.id}`)
      .subscribe({
        next: response => {
          this.successMessage =
            response.message || 'Customer deleted successfully.';
          this.selectedCustomer = null;
          this.loadCustomers();
        },
        error: error => {
          this.errorMessage =
            error.error?.message || 'Unable to delete customer.';
        }
      });
  }

  cancelForm(): void {
    this.showForm = false;
    this.resetForm();
  }

  private resetForm(): void {
    this.form = {
      fullName: '',
      companyName: '',
      email: '',
      phone: '',
      address: '',
      notes: '',
      active: true
    };
  }
}


