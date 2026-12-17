
import { Routes } from '@angular/router';

import { Login } from './features/auth/login/login';
import { Dashboard } from './features/dashboard/dashboard/dashboard';
import { Customers } from './features/customers/customers/customers';
import { Products } from './features/products/products/products';
import { Categories } from './features/categories/categories/categories';
import { Inventory } from './features/inventory/inventory/inventory';
import { Sales } from './features/sales/sales/sales';
import { Invoices } from './features/invoices/invoices/invoices';
import { Payments } from './features/payments/payments/payments';
import { Suppliers } from './features/suppliers/suppliers/suppliers';
import { Purchases } from './features/purchases/purchases/purchases';
import { Reports } from './features/reports/reports/reports';
import { Settings } from './features/settings/settings/settings';
import { SettingsDetail } from './features/settings/settings-detail/settings-detail';

import { MainLayout } from './core/layout/main-layout/main-layout';
import { authGuard } from './core/guards/auth-guard';

export const routes: Routes = [

  // Login stays outside the main application layout.
  {
    path: 'login',
    component: Login
  },

  // All authenticated pages share one permanent sidebar and topbar.
  {
    path: '',
    component: MainLayout,
    canActivate: [authGuard],
    children: [
      { path: 'dashboard', component: Dashboard },
      { path: 'customers', component: Customers },
      { path: 'products', component: Products },
      { path: 'categories', component: Categories },
      { path: 'inventory', component: Inventory },
      { path: 'sales', component: Sales },
      { path: 'invoices', component: Invoices },
      { path: 'payments', component: Payments },
      { path: 'suppliers', component: Suppliers },
      { path: 'purchases', component: Purchases },
      { path: 'reports', component: Reports },
      { path: 'settings', component: Settings },
      { path: 'settings/:section', component: SettingsDetail},

      // Default authenticated page.
      {
        path: '',
        redirectTo: 'dashboard',
        pathMatch: 'full'
      }
    ]
  },

  // Unknown routes return to login.
  {
    path: '**',
    redirectTo: 'login'
  }
];
