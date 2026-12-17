
import { Component } from '@angular/core';
import { Router } from '@angular/router';

@Component({
  selector: 'app-settings',
  standalone: true,
  imports: [],
  templateUrl: './settings.html',
  styleUrl: './settings.scss'
})
export class Settings {

  constructor(private router: Router) {}

  settingsSections = [
    {
      title: 'Company Profile',
      description: 'Manage your business name, address, contact details and company logo.',
      icon: '🏢',
      route: 'company'
    },
    {
      title: 'User Management',
      description: 'Create, manage and monitor user accounts and account status.',
      icon: '👥',
      route: 'users'
    },
    {
      title: 'Roles & Permissions',
      description: 'Manage system roles and control access to application modules.',
      icon: '🔐',
      route: 'roles'
    },
    {
      title: 'System Preferences',
      description: 'Configure currency, date format, timezone and application preferences.',
      icon: '⚙️',
      route: 'preferences'
    },
    {
      title: 'Security Settings',
      description: 'Manage password policies, authentication and session security.',
      icon: '🛡️',
      route: 'security'
    },
    {
      title: 'Backup & Maintenance',
      description: 'Manage database backups and monitor system maintenance information.',
      icon: '💾',
      route: 'backup'
    }
  ];

  openSection(section: string): void {
    this.router.navigate(['/settings', section]);
  }
}
