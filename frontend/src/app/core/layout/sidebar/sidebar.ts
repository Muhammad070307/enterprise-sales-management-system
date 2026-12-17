
import { Component, OnInit } from '@angular/core';
import { RouterLink, RouterLinkActive } from '@angular/router';

interface MenuItem {
  label: string;
  route: string;
  icon: string;
}

interface MenuGroup {
  title: string;
  items: MenuItem[];
}

interface StoredUser {
  fullName?: string;
  email?: string;
  roles?: string[];
}

@Component({
  selector: 'app-sidebar',
  standalone: true,
  imports: [RouterLink, RouterLinkActive],
  templateUrl: './sidebar.html',
  styleUrl: './sidebar.scss'
})
export class Sidebar implements OnInit {
  userName = 'User';
  userRole = 'Account';
  initials = 'U';

  menuGroups: MenuGroup[] = [];

  private readonly dashboard: MenuGroup = {
    title: 'MAIN MENU',
    items: [
      { label: 'Dashboard', route: '/dashboard', icon: '▦' }
    ]
  };

  private readonly businessItems: MenuItem[] = [
    { label: 'Customers', route: '/customers', icon: '♙' },
    { label: 'Products', route: '/products', icon: '▤' },
    { label: 'Categories', route: '/categories', icon: '▣' },
    { label: 'Inventory', route: '/inventory', icon: '⇄' },
    { label: 'Sales & Orders', route: '/sales', icon: '🛒' },
    { label: 'Invoices', route: '/invoices', icon: '▧' },
    { label: 'Payments', route: '/payments', icon: '₦' }
  ];

  ngOnInit(): void {
    this.loadUserAndMenu();
  }

  private loadUserAndMenu(): void {
    const storedUser = sessionStorage.getItem('esms_user');

    if (!storedUser) {
      this.menuGroups = [this.dashboard];
      return;
    }

    try {
      const user: StoredUser = JSON.parse(storedUser);
      const role = user.roles?.[0] || '';

      this.userName = user.fullName || user.email || 'User';
      this.userRole = this.getRoleName(role);

      this.initials = this.userName
        .split(' ')
        .filter(Boolean)
        .slice(0, 2)
        .map(part => part.charAt(0).toUpperCase())
        .join('') || 'U';

      this.menuGroups = this.getMenuForRole(role);
    } catch {
      this.menuGroups = [this.dashboard];
    }
  }

  private getRoleName(role: string): string {
    const names: Record<string, string> = {
      SUPER_ADMIN: 'Super Admin',
      SALES_MANAGER: 'Sales Manager',
      SALES_REPRESENTATIVE: 'Sales Representative',
      CASHIER: 'Cashier'
    };

    return names[role] || 'Account';
  }

  private getMenuForRole(role: string): MenuGroup[] {
    const groups: MenuGroup[] = [this.dashboard];

    const addGroup = (title: string, items: MenuItem[]): void => {
      if (items.length) {
        groups.push({ title, items });
      }
    };

    switch (role) {
      case 'SUPER_ADMIN':
        addGroup('BUSINESS OPERATIONS', this.businessItems);
        addGroup('MANAGEMENT', [
          { label: 'Suppliers', route: '/suppliers', icon: '♧' },
          { label: 'Purchases', route: '/purchases', icon: '▣' },
          { label: 'Reports', route: '/reports', icon: '▥' },
          { label: 'Settings', route: '/settings', icon: '⚙' }
        ]);
        break;

      case 'SALES_MANAGER':
        addGroup('BUSINESS OPERATIONS', this.businessItems.filter(item =>
          ['Customers', 'Products', 'Categories', 'Inventory',
           'Sales & Orders', 'Invoices', 'Payments'].includes(item.label)
        ));
        addGroup('MANAGEMENT', [
          { label: 'Suppliers', route: '/suppliers', icon: '♧' },
          { label: 'Purchases', route: '/purchases', icon: '▣' },
          { label: 'Reports', route: '/reports', icon: '▥' }
        ]);
        break;

      case 'SALES_REPRESENTATIVE':
        addGroup('SALES WORKSPACE', this.businessItems.filter(item =>
          ['Customers', 'Products', 'Categories', 'Inventory',
           'Sales & Orders', 'Invoices'].includes(item.label)
        ));
        break;

      case 'CASHIER':
        addGroup('CASHIER WORKSPACE', this.businessItems.filter(item =>
          ['Customers', 'Sales & Orders', 'Invoices', 'Payments'].includes(item.label)
        ));
        break;

      default:
        break;
    }

    return groups;
  }
}
