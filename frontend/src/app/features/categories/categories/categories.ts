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
  createdAt?: string;
  updatedAt?: string;
}

interface CategoryRequest {
  name: string;
  description: string;
  active: boolean;
}

@Component({
  selector: 'app-categories',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './categories.html',
  styleUrl: './categories.scss'
})
export class Categories implements OnInit {
 private api = inject(Api);
private cdr = inject(ChangeDetectorRef);

  categories: Category[] = [];
  filteredCategories: Category[] = [];

  searchTerm = '';
  loading = false;
  saving = false;
  showForm = false;
  editingId: number | null = null;

  errorMessage = '';
  successMessage = '';

  form: CategoryRequest = this.emptyForm();

  ngOnInit(): void {
    this.loadCategories();
  }

  private emptyForm(): CategoryRequest {
    return {
      name: '',
      description: '',
      active: true
    };
  }

  get activeCount(): number {
    return this.categories.filter(category => category.active).length;
  }

  get inactiveCount(): number {
    return this.categories.filter(category => !category.active).length;
  }

  loadCategories(): void {
  this.loading = true;
  this.errorMessage = '';
  this.cdr.detectChanges();

  this.api.get<ApiEnvelope<Category[]>>('/categories').subscribe({
    next: response => {
      this.categories = response.data ?? [];
      this.applySearch();
      this.loading = false;
      this.cdr.detectChanges();
    },
    error: error => {
      this.errorMessage = error.error?.message ||
        'Unable to load categories. Please log in again if your session has expired.';
      this.loading = false;
      this.cdr.detectChanges();
    }
  });
}

  applySearch(): void {
    const term = this.searchTerm.trim().toLowerCase();

    this.filteredCategories = this.categories.filter(category =>
      category.name.toLowerCase().includes(term) ||
      (category.description || '').toLowerCase().includes(term)
    );
  }

  openAddForm(): void {
    this.editingId = null;
    this.form = this.emptyForm();
    this.errorMessage = '';
    this.successMessage = '';
    this.showForm = true;
  }

  openEditForm(category: Category): void {
    this.editingId = category.id;
    this.form = {
      name: category.name,
      description: category.description || '',
      active: category.active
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

  saveCategory(): void {
    this.errorMessage = '';
    this.successMessage = '';

    if (!this.form.name.trim()) {
      this.errorMessage = 'Category name is required.';
      return;
    }

    this.saving = true;

    const request = this.editingId
      ? this.api.put<ApiEnvelope<Category>>(
          `/categories/${this.editingId}`, this.form
        )
      : this.api.post<ApiEnvelope<Category>>('/categories', this.form);

    request.subscribe({
      next: response => {
        this.successMessage = response.message ||
          (this.editingId
            ? 'Category updated successfully.'
            : 'Category created successfully.');

        this.saving = false;
        this.closeForm();
        this.loadCategories();
      },
      error: error => {
        this.errorMessage = error.error?.message ||
          'Unable to save category. Please check the information and try again.';
        this.saving = false;
      }
    });
  }

  deleteCategory(category: Category): void {
    const confirmed = window.confirm(
      `Are you sure you want to delete the "${category.name}" category?`
    );

    if (!confirmed) return;

    this.errorMessage = '';
    this.successMessage = '';

    this.api.delete<ApiEnvelope<void>>(
      `/categories/${category.id}`
    ).subscribe({
      next: response => {
        this.successMessage = response.message ||
          'Category deleted successfully.';
        this.loadCategories();
      },
      error: error => {
        this.errorMessage = error.error?.message ||
          'Unable to delete this category. It may have products assigned to it.';
      }
    });
  }
}

