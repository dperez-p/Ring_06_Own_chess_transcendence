import { Injectable, computed, inject, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Router } from '@angular/router';
import { Observable, tap } from 'rxjs';

export interface User {
  id: number;
  email: string;
  username: string;
}

// With 2FA pending, "token" and "user" are null and "mfaToken" is set.
export interface AuthResponse {
  token: string | null;
  user: User | null;
  mfaRequired: boolean;
  mfaToken: string | null;
}

export interface RegisterData {
  email: string;
  username: string;
  password: string;
}

const TOKEN_KEY = 'token';

// providedIn: 'root' = one single instance shared by the whole app.
@Injectable({ providedIn: 'root' })
export class AuthService {
  private http = inject(HttpClient);
  private router = inject(Router);

  readonly token = signal<string | null>(this.readToken());
  readonly user = signal<User | null>(null);
  // A computed signal is recalculated automatically when the signals it reads change.
  readonly isLoggedIn = computed(() => this.token() !== null);

  register(data: RegisterData): Observable<User> {
    return this.http.post<User>('/api/auth/register', data);
  }

  login(email: string, password: string): Observable<AuthResponse> {
    return this.http.post<AuthResponse>('/api/auth/login', { email, password }).pipe(
      // tap runs a side effect without changing the value that flows through.
      tap((res) => this.startSession(res)),
    );
  }

  // Second step of a 2FA login: the temporary token plus the code.
  loginWithMfa(mfaToken: string, code: string): Observable<AuthResponse> {
    return this.http.post<AuthResponse>('/api/auth/login/2fa', { mfaToken, code }).pipe(
      tap((res) => this.startSession(res)),
    );
  }

  // Used by the OAuth callback page: the backend already issued the token.
  setToken(token: string): void {
    try { localStorage.setItem(TOKEN_KEY, token); } catch { /* ignore */ }
    this.token.set(token);
    this.loadUser();
  }

  // On app start, if there is a saved token, ask the backend who we are.
  loadUser(): void {
    if (!this.token()) {
      return;
    }
    this.http.get<User>('/api/auth/me').subscribe({
      next: (u) => this.user.set(u),
      error: () => this.logout(), // expired or invalid token
    });
  }

  logout(): void {
    try {
      localStorage.removeItem(TOKEN_KEY);
    } catch {
      // storage unavailable: nothing to remove
    }
    this.token.set(null);
    this.user.set(null);
    this.router.navigate(['/login']);
  }

  // With 2FA pending the response has no token yet: there is nothing to save.
  private startSession(res: AuthResponse): void {
    if (res.token && res.user) {
      this.saveToken(res.token);
      this.user.set(res.user);
    }
  }

  private saveToken(token: string): void {
    try {
      localStorage.setItem(TOKEN_KEY, token);
    } catch {
      // storage unavailable: the session will only last until the page is reloaded
    }
    this.token.set(token);
  }

  private readToken(): string | null {
    try {
      return localStorage.getItem(TOKEN_KEY);
    } catch {
      return null;
    }
  }
}
