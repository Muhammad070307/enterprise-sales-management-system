import { Injectable, inject } from '@angular/core';
import { Router } from '@angular/router';
import { Observable, tap } from 'rxjs';
import { Api } from './api';
import { LoginRequest, AuthResponse, ApiResponse } from '../models/auth';

@Injectable({ providedIn: 'root' })
export class Auth {
  private api = inject(Api);
  private router = inject(Router);

  private readonly tokenKey = 'esms_access_token';
  private readonly userKey = 'esms_user';

  login(credentials: LoginRequest): Observable<ApiResponse<AuthResponse>> {
    return this.api.post<ApiResponse<AuthResponse>>(
      '/auth/login',
      credentials
    ).pipe(
      tap(response => {
        const token = response.data?.accessToken;

        if (!token) {
          throw new Error('Login response did not contain an access token.');
        }

        sessionStorage.setItem(this.tokenKey, token);

        if (response.data.user) {
          sessionStorage.setItem(
            this.userKey,
            JSON.stringify(response.data.user)
          );
        }
      })
    );
  }

  getToken(): string | null {
    return sessionStorage.getItem(this.tokenKey);
  }

  isAuthenticated(): boolean {
    return !!this.getToken();
  }

  logout(): void {
    sessionStorage.removeItem(this.tokenKey);
    sessionStorage.removeItem(this.userKey);
    this.router.navigate(['/login']);
  }
}
