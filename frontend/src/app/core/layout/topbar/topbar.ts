import { Component, OnInit, inject } from '@angular/core';
import { DOCUMENT } from '@angular/common';
import { Auth } from '../../services/auth';

interface StoredUser {
  fullName?: string;
  email?: string;
  roles?: string[];
}

@Component({
  selector: 'app-topbar',
  standalone: true,
  imports: [],
  templateUrl: './topbar.html',
  styleUrl: './topbar.scss'
})
export class Topbar implements OnInit {
  private auth = inject(Auth);
  private document = inject(DOCUMENT);

  isDarkMode = false;
  userName = 'Super Admin';
  userRole = 'Administrator';
  initials = 'SA';

  ngOnInit(): void {
    const savedTheme = this.document.defaultView?.localStorage
      .getItem('esms_theme');

    this.isDarkMode = savedTheme === 'dark';
    this.applyTheme();

    const storedUser = sessionStorage.getItem('esms_user');

    if (storedUser) {
      try {
        const user: StoredUser = JSON.parse(storedUser);

        this.userName = user.fullName || user.email || 'Super Admin';
        this.userRole = user.roles?.[0] || 'Administrator';

        this.initials = this.userName
          .split(' ')
          .filter(Boolean)
          .slice(0, 2)
          .map(part => part.charAt(0).toUpperCase())
          .join('') || 'SA';
      } catch {
        this.userName = 'Super Admin';
      }
    }
  }

  toggleTheme(): void {
    this.isDarkMode = !this.isDarkMode;
    this.applyTheme();

    this.document.defaultView?.localStorage.setItem(
      'esms_theme',
      this.isDarkMode ? 'dark' : 'light'
    );
  }

  private applyTheme(): void {
    this.document.documentElement.classList.toggle(
      'dark-theme',
      this.isDarkMode
    );
  }

  logout(): void {
    this.auth.logout();
  }
}
