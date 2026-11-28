import { inject, Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Router } from '@angular/router';
export interface LoginResponse {
  id: number;
  name: string;
  email: string;
  token: string;
  tokenType: string;
  role: string;
}

export interface UserResponse {
  id: number;
  name: string;
  email: string;
}

export interface ForgotPasswordResponse {
  message: string;
  resetToken: string | null;
}

export interface ResetPasswordResponse {
  message: string;
}

@Injectable({
  providedIn: 'root',
})
export class Auth {
  constructor() {
    if (this.getToken()) {
      this.startLogoutTimer();
    }
  }

  private router = inject(Router);

  private http = inject(HttpClient);

  private logoutTimer: ReturnType<typeof setTimeout> | null = null;

  private apiUri = '/api/users';

  login(email: string, password: string) {
    return this.http.post<LoginResponse>(`${this.apiUri}/login`, {
      email: email,
      password: password,
    });
  }

  saveToken(token: string): void {
    sessionStorage.setItem('quickbite_token', token);
    this.startLogoutTimer();
  }

  getToken(): string | null {
    return sessionStorage.getItem('quickbite_token');
  }

  getUser() {
    return this.http.get<UserResponse>(`${this.apiUri}/getuser`);
  }

  saveUser(user: UserResponse): void {
    sessionStorage.setItem('quickbite_user', JSON.stringify(user));
  }

  getSavedUser(): UserResponse | null {
    const user = sessionStorage.getItem('quickbite_user');

    return user ? (JSON.parse(user) as UserResponse) : null;
  }

  logout() {
    return this.http.post<void>(`${this.apiUri}/logout`, {});
  }

  clearsession(): void {
    this.clearLogoutTimer();
    sessionStorage.removeItem('quickbite_token');
    sessionStorage.removeItem('quickbite_user');
    sessionStorage.removeItem('quickbite_role');
  }

  saveRole(role: string): void {
    sessionStorage.setItem('quickbite_role', role);
  }

  getRole(): string | null {
    return sessionStorage.getItem('quickbite_role');
  }

  isTokenexpired(): boolean {
    const token = this.getToken();

    if (!token) {
      return true;
    }

    try {
      const parts = token.split('.');

      if (parts.length !== 3) {
        return true;
      }

      const base64Url = parts[1].replace(/-/g, '+').replace(/_/g, '/');

      const payload = JSON.parse(atob(base64Url));

      if (typeof payload.exp !== 'number' || !Number.isFinite(payload.exp)) {
        return true;
      }

      const currentTime = Math.floor(Date.now() / 1000);

      return payload.exp <= currentTime;
    } catch {
      return true;
    }
  }

  private clearLogoutTimer(): void {
    if (this.logoutTimer !== null) {
      clearTimeout(this.logoutTimer);

      this.logoutTimer = null;
    }
  }

  startLogoutTimer(): void {
    this.clearLogoutTimer();

    const token = this.getToken();

    if (!token) {
      return;
    }

    try {
      const parts = token.split('.');

      const base64Url = parts[1].replace(/-/g, '+').replace(/_/g, '/');

      const payload = JSON.parse(atob(base64Url));

      if (typeof payload.exp !== 'number' || !Number.isFinite(payload.exp)) {
        throw new Error('Invalid token expiration');
      }

      const remainingTime = payload.exp * 1000 - Date.now();

      if (remainingTime <= 0) {
        this.clearsession();

        this.router.navigate(['/login']);

        return;
      }

      this.logoutTimer = setTimeout(() => {
        console.log('Logout timer triggered');
        if (this.getToken() === token) {
          this.clearsession();

          this.router.navigate(['/login']);
        }
      }, remainingTime);
    } catch {
      this.clearsession();

      this.router.navigate(['/login']);
    }
  }

  register(name: string, email: string, password: string) {
    return this.http.post<UserResponse>(`${this.apiUri}/register`, {
      name: name,
      email: email,
      password: password,
    });
  }

  forgotpassword(email: string) {
    return this.http.post<ForgotPasswordResponse>(`${this.apiUri}/forgot-pass`, {
      email: email,
    });
  }

  resetpassword(resetToken: string, newPassword: string) {
    return this.http.post<ResetPasswordResponse>(`${this.apiUri}/reset-pass`, {
      resetToken: resetToken,
      newPassword: newPassword,
    });
  }
}
