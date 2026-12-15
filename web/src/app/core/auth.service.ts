import { Injectable, computed, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Router } from '@angular/router';
import { tap } from 'rxjs';
import { environment } from '../../environments/environment';

export interface AuthResponse {
  userId: string;
  email: string;
  displayName: string;
  accessToken: string;
  refreshToken: string;
  expiresAt: string;
}

const ACCESS = 'vyraid.access';
const REFRESH = 'vyraid.refresh';
const USER = 'vyraid.user';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly userSignal = signal<AuthResponse | null>(this.readUser());
  readonly user = this.userSignal.asReadonly();
  readonly isAuthenticated = computed(() => !!this.userSignal());

  constructor(private http: HttpClient, private router: Router) {}

  token(): string | null {
    return localStorage.getItem(ACCESS);
  }

  register(payload: { email: string; displayName: string; password: string }) {
    return this.http.post<AuthResponse>(`${environment.apiBase}/auth/register`, payload).pipe(tap((res) => this.store(res)));
  }

  login(payload: { email: string; password: string }) {
    return this.http.post<AuthResponse>(`${environment.apiBase}/auth/login`, payload).pipe(tap((res) => this.store(res)));
  }

  logout() {
    localStorage.removeItem(ACCESS);
    localStorage.removeItem(REFRESH);
    localStorage.removeItem(USER);
    this.userSignal.set(null);
    this.router.navigateByUrl('/login');
  }

  private store(res: AuthResponse) {
    localStorage.setItem(ACCESS, res.accessToken);
    localStorage.setItem(REFRESH, res.refreshToken);
    localStorage.setItem(USER, JSON.stringify(res));
    this.userSignal.set(res);
  }

  private readUser(): AuthResponse | null {
    const raw = localStorage.getItem(USER);
    return raw ? JSON.parse(raw) : null;
  }
}
