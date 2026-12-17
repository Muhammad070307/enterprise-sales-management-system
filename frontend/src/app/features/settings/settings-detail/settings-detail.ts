import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Component, OnInit, ChangeDetectorRef, inject } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { Api } from '../../../core/services/api';
// ==================== INTERFACES ====================

interface User {
  id: number;
  fullName: string;
  email: string;
  enabled: boolean;
  roles: string[];
}

interface Permission {
  id: number;
  code: string;
  description: string;
}

interface Role {
  id: number;
  code: string;
  name: string;
  permissions: Permission[];
}

interface SystemPreferences {
  currency: string;
  language: string;
  timeZone: string;
  dateFormat: string;
  recordsPerPage: number;
  emailNotifications: boolean;
  inAppNotifications: boolean;
}

interface SecuritySettings {
  minimumPasswordLength: number;
  requireUppercase: boolean;
  requireLowercase: boolean;
  requireNumber: boolean;
  requireSpecial: boolean;
  maximumFailedAttempts: number;
  lockoutDurationMinutes: number;
  sessionTimeoutSeconds: number;
  createdAt?: string;
  updatedAt?: string;
}

interface CompanyProfile {
  companyName: string;
  legalName: string;
  registrationNumber: string;
  taxIdentificationNumber: string;
  email: string;
  phone: string;
  website: string;
  address: string;
  city: string;
  state: string;
  country: string;
  logoUrl: string;
}

interface BackupInfo {
  fileName: string;
  sizeBytes: number;
  createdAt: string;
}

interface ApiResponse<T> {
  success: boolean;
  message: string;
  data: T;
  timestamp: string;
}

// ==================== COMPONENT ====================

@Component({
  selector: 'app-settings-detail',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  templateUrl: './settings-detail.html',
  styleUrl: './settings-detail.scss'
})
export class SettingsDetail implements OnInit {

  private route = inject(ActivatedRoute);
  private api = inject(Api);
  private cdr = inject(ChangeDetectorRef);

  section = '';

  // ==================== USERS ====================

  users: User[] = [];
  loadingUsers = false;
  usersError = '';

  // ==================== CREATE USER ====================

newUser = {
  fullName: '',
  email: '',
  password: '',
  roleCode: 'SALES_MANAGER'
};

readonly availableUserRoles = [
  { code: 'SALES_MANAGER', name: 'Sales Manager' },
  { code: 'SALES_REPRESENTATIVE', name: 'Sales Representative' },
  { code: 'CASHIER', name: 'Cashier' }
];

creatingUser = false;
createUserError = '';
createUserSuccess = '';

  // ==================== ROLES ====================

  roles: Role[] = [];
  loadingRoles = false;
  rolesError = '';

  // ==================== ROLES PAGINATION ====================

  readonly Math = Math;
  currentRolePage = 1;
  readonly rolePageSize = 10;
  readonly permissionPageSize = 10;
  permissionPages: Record<number, number> = {};

  // ==================== SYSTEM PREFERENCES ====================

  preferences: SystemPreferences = this.getDefaultPreferences();
  loadingPreferences = false;
  savingPreferences = false;
  preferencesError = '';
  preferencesSuccess = '';

  getDefaultPreferences(): SystemPreferences {
    return {
      currency: 'NGN',
      language: 'en',
      timeZone: 'Africa/Lagos',
      dateFormat: 'dd/MM/yyyy',
      recordsPerPage: 10,
      emailNotifications: true,
      inAppNotifications: true
    };
  }

  // ==================== SECURITY SETTINGS ====================

  securitySettings: SecuritySettings = this.getDefaultSecuritySettings();
  loadingSecurity = false;
  savingSecurity = false;
  securityError = '';
  securitySuccess = '';

  getDefaultSecuritySettings(): SecuritySettings {
    return {
      minimumPasswordLength: 8,
      requireUppercase: true,
      requireLowercase: true,
      requireNumber: true,
      requireSpecial: true,
      maximumFailedAttempts: 5,
      lockoutDurationMinutes: 15,
      sessionTimeoutSeconds: 900
    };
  }

  // ==================== COMPANY PROFILE ====================

companyProfile: CompanyProfile = this.getDefaultCompanyProfile();
loadingCompany = false;
savingCompany = false;
companyError = '';
companySuccess = '';

getDefaultCompanyProfile(): CompanyProfile {
  return {
    companyName: '',
    legalName: '',
    registrationNumber: '',
    taxIdentificationNumber: '',
    email: '',
    phone: '',
    website: '',
    address: '',
    city: '',
    state: '',
    country: 'Nigeria',
    logoUrl: ''
  };
}

loadCompanyProfile(): void {
  this.loadingCompany = true;
  this.companyError = '';
  this.companySuccess = '';
  this.cdr.detectChanges();

  this.api.get<ApiResponse<CompanyProfile>>(
    '/settings/company-profile'
  ).subscribe({
    next: response => {
      this.companyProfile = {
        ...this.getDefaultCompanyProfile(),
        ...(response.data ?? {})
      };

      this.loadingCompany = false;
      this.cdr.detectChanges();
    },
    error: error => {
      this.loadingCompany = false;

      this.companyError = error.status === 401
        ? 'Your session has expired. Please sign in again.'
        : 'Unable to load company profile. Please try again.';

      this.cdr.detectChanges();
    }
  });
}

saveCompanyProfile(): void {
  if (this.savingCompany || this.loadingCompany) {
    return;
  }

  this.savingCompany = true;
  this.companyError = '';
  this.companySuccess = '';
  this.cdr.detectChanges();

  this.api.put<ApiResponse<CompanyProfile>>(
    '/settings/company-profile',
    this.companyProfile
  ).subscribe({
    next: response => {
      this.companyProfile = {
        ...this.companyProfile,
        ...(response.data ?? {})
      };

      this.savingCompany = false;
      this.companySuccess = 'Company profile saved successfully.';
      this.cdr.detectChanges();
    },
    error: error => {
      this.savingCompany = false;

      if (error.status === 401) {
        this.companyError = 'Your session has expired. Please sign in again.';
      } else if (error.status === 403) {
        this.companyError = 'Only the Super Admin can update company details.';
      } else if (error.status === 400) {
        this.companyError = error.error?.message || 'Please check the company details.';
      } else {
        this.companyError = 'Unable to save company profile. Please try again.';
      }

      this.cdr.detectChanges();
    }
  });
}

  // ==================== SETTINGS INFORMATION ====================

  settingsData: Record<string, {
    title: string;
    description: string;
    icon: string;
  }> = {
    company: {
      title: 'Company Profile',
      description: 'Manage your organization information, business address, contact details and company branding.',
      icon: 'CP'
    },
    users: {
      title: 'User Management',
      description: 'View application users, their assigned roles and account status.',
      icon: 'UM'
    },
    roles: {
      title: 'Roles & Permissions',
      description: 'View existing user roles and the permissions assigned to each role.',
      icon: 'RP'
    },
    preferences: {
      title: 'System Preferences',
      description: 'Configure system-wide application preferences.',
      icon: 'SP'
    },
    security: {
      title: 'Security Settings',
      description: 'Manage password policies, authentication and session security.',
      icon: 'SS'
    },
    backup: {
      title: 'Backup & Maintenance',
      description: 'Manage database backup information and system maintenance.',
      icon: 'BM'
    }
  };


  // ==================== BACKUP & MAINTENANCE ====================

  backups: BackupInfo[] = [];
  loadingBackups = false;
  creatingBackup = false;
  downloadingBackup = '';
  backupError = '';
  backupSuccess = '';

  loadBackups(): void {
    this.loadingBackups = true;
    this.backupError = '';
    this.cdr.detectChanges();

    this.api.get<BackupInfo[]>('/settings/backup').subscribe({
      next: response => {
        this.backups = response ?? [];
        this.loadingBackups = false;
        this.cdr.detectChanges();
      },
      error: error => {
        this.loadingBackups = false;

        if (error.status === 401) {
          this.backupError = 'Your session has expired. Please sign in again.';
        } else if (error.status === 403) {
          this.backupError = 'Only the Super Admin can access database backups.';
        } else {
          this.backupError = 'Unable to load backup history.';
        }

        this.cdr.detectChanges();
      }
    });
  }

  createBackup(): void {
    if (this.creatingBackup || this.loadingBackups) {
      return;
    }

    this.creatingBackup = true;
    this.backupError = '';
    this.backupSuccess = '';
    this.cdr.detectChanges();

    this.api.post<BackupInfo>(
      '/settings/backup/create',
      {}
    ).subscribe({
      next: response => {
        this.creatingBackup = false;
        this.backupSuccess =
          `Backup created successfully: ${response.fileName}`;

        this.loadBackups();
        this.cdr.detectChanges();
      },
      error: error => {
        this.creatingBackup = false;

        if (error.status === 401) {
          this.backupError = 'Your session has expired. Please sign in again.';
        } else if (error.status === 403) {
          this.backupError = 'Only the Super Admin can create database backups.';
        } else {
          this.backupError =
            error.error?.message || 'Database backup failed. Please try again.';
        }

        this.cdr.detectChanges();
      }
    });
  }

  downloadBackup(fileName: string): void {
    if (this.downloadingBackup) {
      return;
    }

    this.downloadingBackup = fileName;
    this.backupError = '';
    this.backupSuccess = '';
    this.cdr.detectChanges();

    this.api.download(
      `/settings/backup/download/${encodeURIComponent(fileName)}`
    ).subscribe({
      next: blob => {
        const url = window.URL.createObjectURL(blob);
        const link = document.createElement('a');

        link.href = url;
        link.download = fileName;

        document.body.appendChild(link);
        link.click();
        document.body.removeChild(link);

        window.URL.revokeObjectURL(url);

        this.downloadingBackup = '';
        this.backupSuccess = `Backup download started: ${fileName}`;
        this.cdr.detectChanges();
      },
      error: error => {
        this.downloadingBackup = '';

        if (error.status === 401) {
          this.backupError = 'Your session has expired. Please sign in again.';
        } else if (error.status === 403) {
          this.backupError = 'You are not authorized to download backups.';
        } else {
          this.backupError = 'Unable to download this backup.';
        }

        this.cdr.detectChanges();
      }
    });
  }

  formatBackupSize(bytes: number): string {
    if (bytes < 1024) {
      return `${bytes} B`;
    }

    if (bytes < 1024 * 1024) {
      return `${(bytes / 1024).toFixed(2)} KB`;
    }

    return `${(bytes / (1024 * 1024)).toFixed(2)} MB`;
  }

  // ==================== INITIALIZATION ====================

  ngOnInit(): void {
    this.route.paramMap.subscribe(params => {
      this.section = params.get('section') ?? '';

      // Users
      if (this.section === 'users') {
        this.loadUsers();
      } else {
        this.users = [];
        this.loadingUsers = false;
        this.usersError = '';
      }

      // Roles
      if (this.section === 'roles') {
        this.loadRoles();
      } else {
        this.roles = [];
        this.loadingRoles = false;
        this.rolesError = '';
      }

      // System Preferences
      if (this.section === 'preferences') {
        this.loadPreferences();
      } else {
        this.loadingPreferences = false;
        this.preferencesError = '';
        this.preferencesSuccess = '';
      }
      // Company Profile
if (this.section === 'company') {
  this.loadCompanyProfile();
} else {
  this.loadingCompany = false;
  this.companyError = '';
  this.companySuccess = '';
}

      // Security Settings
      if (this.section === 'security') {
        this.loadSecuritySettings();
      } else {
        this.loadingSecurity = false;
        this.securityError = '';
        this.securitySuccess = '';
      }

      // Backup & Maintenance
if (this.section === 'backup') {
  this.loadBackups();
} else {
  this.loadingBackups = false;
  this.backupError = '';
  this.backupSuccess = '';
}
    });
  }

  get currentSection() {
    return this.settingsData[this.section];
  }

  // ==================== USER MANAGEMENT ====================

  loadUsers(): void {
    this.loadingUsers = true;
    this.usersError = '';
    this.users = [];
    this.cdr.detectChanges();

    this.api.get<ApiResponse<User[]>>('/users').subscribe({
      next: response => {
        this.users = response.data ?? [];
        this.loadingUsers = false;
        this.cdr.detectChanges();
      },
      error: error => {
        this.loadingUsers = false;

        if (error.status === 401) {
          this.usersError = 'Your session has expired. Please log out and sign in again.';
        } else if (error.status === 403) {
          this.usersError = 'You do not have permission to view users.';
        } else {
          this.usersError = 'Unable to load users. Please check your connection and try again.';
        }

        this.cdr.detectChanges();
      }
    });
  }

      createUser(): void {
  this.createUserError = '';
  this.createUserSuccess = '';

  if (
    !this.newUser.fullName.trim() ||
    !this.newUser.email.trim() ||
    !this.newUser.password ||
    !this.newUser.roleCode
  ) {
    this.createUserError = 'Please complete all required fields.';
    return;
  }

  if (this.newUser.password.length < 12) {
    this.createUserError = 'Password must contain at least 12 characters.';
    return;
  }

  if (this.newUser.password.length > 72) {
    this.createUserError = 'Password cannot exceed 72 characters.';
    return;
  }

  this.creatingUser = true;

  const payload = {
    fullName: this.newUser.fullName.trim(),
    email: this.newUser.email.trim(),
    password: this.newUser.password,
    roleCode: this.newUser.roleCode
  };

  this.api.post<ApiResponse<User>>('/users', payload).subscribe({
    next: response => {
      this.creatingUser = false;
      this.createUserSuccess =
        response.message || 'User account created successfully.';

      this.newUser = {
        fullName: '',
        email: '',
        password: '',
        roleCode: 'SALES_MANAGER'
      };

      this.loadUsers();
      this.cdr.detectChanges();
    },
    error: error => {
      this.creatingUser = false;

      if (error.status === 401) {
        this.createUserError =
          'Your session has expired. Please sign in again.';
      } else if (error.status === 403) {
        this.createUserError =
          'You do not have permission to create user accounts.';
      } else if (error.status === 409) {
        this.createUserError =
          'An account with this email address already exists.';
      } else if (error.status === 400) {
        this.createUserError =
          error.error?.message || 'Invalid account details. Check your entries.';
      } else {
        this.createUserError =
          'Unable to create account. Please try again.';
      }

      this.cdr.detectChanges();
    }
  });
}

  // ==================== ROLES MANAGEMENT ====================

  loadRoles(): void {
    this.loadingRoles = true;
    this.rolesError = '';
    this.roles = [];
    this.cdr.detectChanges();

    this.api.get<ApiResponse<Role[]>>('/roles').subscribe({
      next: response => {
        this.roles = response.data ?? [];
        this.loadingRoles = false;
        this.cdr.detectChanges();
      },
      error: error => {
        this.loadingRoles = false;

        if (error.status === 401) {
          this.rolesError = 'Your session has expired. Please log out and sign in again.';
        } else if (error.status === 403) {
          this.rolesError = 'You do not have permission to view roles and permissions.';
        } else {
          this.rolesError = 'Unable to load roles. Please check your connection and try again.';
        }

        this.cdr.detectChanges();
      }
    });
  }

  get paginatedRoles(): Role[] {
    const start = (this.currentRolePage - 1) * this.rolePageSize;
    return this.roles.slice(start, start + this.rolePageSize);
  }

  get totalRolePages(): number {
    return Math.max(1, Math.ceil(this.roles.length / this.rolePageSize));
  }

  getRolePageNumber(index: number): number {
    return ((this.currentRolePage - 1) * this.rolePageSize) + index + 1;
  }

  setRolePage(page: number): void {
    this.currentRolePage = Math.max(1, Math.min(page, this.totalRolePages));
  }

  getPermissionPage(role: Role): number {
    return this.permissionPages[role.id] ?? 1;
  }

  getPaginatedPermissions(role: Role): Permission[] {
    const page = this.getPermissionPage(role);
    const start = (page - 1) * this.permissionPageSize;

    return (role.permissions ?? []).slice(
      start,
      start + this.permissionPageSize
    );
  }

  getPermissionTotalPages(role: Role): number {
    return Math.max(
      1,
      Math.ceil((role.permissions?.length ?? 0) / this.permissionPageSize)
    );
  }

  getPermissionStartNumber(role: Role): number {
    return ((this.getPermissionPage(role) - 1) * this.permissionPageSize) + 1;
  }

  setPermissionPage(role: Role, page: number): void {
    this.permissionPages[role.id] = Math.max(
      1,
      Math.min(page, this.getPermissionTotalPages(role))
    );
  }

  getTotalPermissions(): number {
    return this.roles.reduce(
      (total, role) => total + (role.permissions?.length ?? 0),
      0
    );
  }

  getRoleNames(roles: string[]): string {
    return roles?.length
      ? roles.map(role => role.replace(/_/g, ' ')).join(', ')
      : 'No role assigned';
  }

  formatPermissionCode(code: string): string {
    return code
      .split('.')
      .map(part => part.replace(/_/g, ' '))
      .join(' - ');
  }

  formatRoleName(name: string): string {
    return name.replace(/_/g, ' ');
  }

  // ==================== SYSTEM PREFERENCES ====================

  loadPreferences(): void {
    this.loadingPreferences = true;
    this.preferencesError = '';
    this.preferencesSuccess = '';
    this.cdr.detectChanges();

    this.api.get<ApiResponse<SystemPreferences>>('/settings/preferences').subscribe({
      next: response => {
        this.preferences = {
          ...this.getDefaultPreferences(),
          ...(response.data ?? {})
        };

        this.loadingPreferences = false;
        this.cdr.detectChanges();
      },
      error: error => {
        this.loadingPreferences = false;

        if (error.status === 401) {
          this.preferencesError = 'Your session has expired. Please log out and sign in again.';
        } else {
          this.preferencesError = 'Unable to load system preferences. Please check your connection and try again.';
        }

        this.cdr.detectChanges();
      }
    });
  }

  savePreferences(): void {
    if (this.savingPreferences || this.loadingPreferences) {
      return;
    }

    this.savingPreferences = true;
    this.preferencesError = '';
    this.preferencesSuccess = '';
    this.cdr.detectChanges();

    this.api.put<ApiResponse<SystemPreferences>>(
      '/settings/preferences',
      this.preferences
    ).subscribe({
      next: response => {
        this.preferences = {
          ...this.preferences,
          ...(response.data ?? {})
        };

        this.savingPreferences = false;
        this.preferencesSuccess = 'System preferences saved successfully.';
        this.cdr.detectChanges();
      },
      error: error => {
        this.savingPreferences = false;

        if (error.status === 401) {
          this.preferencesError = 'Your session has expired. Please sign in again.';
        } else if (error.status === 403) {
          this.preferencesError = 'Only the Super Admin can update system preferences.';
        } else if (error.status === 400) {
          this.preferencesError = error.error?.message || 'Some preference values are invalid. Please review your selections.';
        } else {
          this.preferencesError = 'Unable to save preferences. Please try again.';
        }

        this.cdr.detectChanges();
      }
    });
  }

  resetPreferences(): void {
    this.preferences = this.getDefaultPreferences();
    this.preferencesError = '';
    this.preferencesSuccess = '';
    this.savePreferences();
  }

  // ==================== SECURITY SETTINGS ====================

  loadSecuritySettings(): void {
    this.loadingSecurity = true;
    this.securityError = '';
    this.securitySuccess = '';
    this.cdr.detectChanges();

    this.api.get<ApiResponse<SecuritySettings>>('/settings/security').subscribe({
      next: response => {
        this.securitySettings = {
          ...this.getDefaultSecuritySettings(),
          ...(response.data ?? {})
        };

        this.loadingSecurity = false;
        this.cdr.detectChanges();
      },
      error: error => {
        this.loadingSecurity = false;

        if (error.status === 401) {
          this.securityError = 'Your session has expired. Please sign in again.';
        } else {
          this.securityError = 'Unable to load security settings. Please try again.';
        }

        this.cdr.detectChanges();
      }
    });
  }

  saveSecuritySettings(): void {
    if (this.savingSecurity || this.loadingSecurity) {
      return;
    }

    this.savingSecurity = true;
    this.securityError = '';
    this.securitySuccess = '';
    this.cdr.detectChanges();

    this.api.put<ApiResponse<SecuritySettings>>(
      '/settings/security',
      this.securitySettings
    ).subscribe({
      next: response => {
        this.securitySettings = {
          ...this.securitySettings,
          ...(response.data ?? {})
        };

        this.savingSecurity = false;
        this.securitySuccess = 'Security settings saved successfully.';
        this.cdr.detectChanges();
      },
      error: error => {
        this.savingSecurity = false;

        if (error.status === 401) {
          this.securityError = 'Your session has expired. Please sign in again.';
        } else if (error.status === 403) {
          this.securityError = 'Only the Super Admin can update security settings.';
        } else if (error.status === 400) {
          this.securityError = error.error?.message || 'Invalid security settings. Please review your values.';
        } else {
          this.securityError = 'Unable to save security settings. Please try again.';
        }

        this.cdr.detectChanges();
      }
    });
  }

}
