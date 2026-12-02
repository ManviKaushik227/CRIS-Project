import { Injectable, computed, inject, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Router } from '@angular/router';
import { tap } from 'rxjs';
import { API } from './api-base';

export type Role = 'ADMIN' | 'OFFICER' | 'VIEWER';
const KNOWN_ROLES: Role[] = ['ADMIN', 'OFFICER', 'VIEWER'];

export interface Session {
  token: string;
  username: string;
  fullName?: string;
  roles: Role[];
  /** Expiry as seconds since epoch, read from the JWT when present. */
  exp?: number;
}

const STORAGE_KEY = 'lams.session';

function decodeJwt(token: string): Record<string, any> {
  try {
    const part = token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/');
    const json = decodeURIComponent(
      atob(part)
        .split('')
        .map((c) => '%' + ('00' + c.charCodeAt(0).toString(16)).slice(-2))
        .join(''),
    );
    return JSON.parse(json);
  } catch {
    return {};
  }
}

/** Accepts ['ROLE_ADMIN'], 'ROLE_ADMIN,ROLE_OFFICER', [{name:'ADMIN'}] and similar shapes. */
function toRoles(raw: unknown): Role[] {
  const list = Array.isArray(raw) ? raw : typeof raw === 'string' ? raw.split(/[ ,]+/) : [];
  const names = list.map((r: any) =>
    String(typeof r === 'object' && r ? (r.name ?? r.authority ?? r.role ?? '') : r)
      .replace(/^ROLE_/, '')
      .toUpperCase(),
  );
  return KNOWN_ROLES.filter((r) => names.includes(r));
}

@Injectable({ providedIn: 'root' })
export class AuthService {
  private http = inject(HttpClient);
  private router = inject(Router);

  readonly session = signal<Session | null>(this.restore());

  readonly token = computed(() => this.session()?.token ?? null);
  readonly displayName = computed(() => {
    const s = this.session();
    return s?.fullName || s?.username || '';
  });
  readonly roleLabel = computed(() => {
    const roles = this.session()?.roles ?? [];
    if (!roles.length) return 'Signed in';
    const r = roles[0];
    return r.charAt(0) + r.slice(1).toLowerCase();
  });

  /**
   * If the login response and the token do not reveal any role, the screens stay
   * visible and the backend remains the one that allows or refuses each call.
   */
  readonly isAdmin = computed(() => {
    const roles = this.session()?.roles ?? [];
    return roles.length === 0 || roles.includes('ADMIN');
  });
  readonly canWrite = computed(() => {
    const roles = this.session()?.roles ?? [];
    return roles.length === 0 || roles.includes('ADMIN') || roles.includes('OFFICER');
  });

  login(username: string, password: string) {
    return this.http.post<any>(`${API}/auth/login`, { username, password }).pipe(
      tap((res) => this.start(res, username)),
    );
  }

  /** True when a session exists and its token has not expired. */
  valid(): boolean {
    const s = this.session();
    if (!s) return false;
    if (s.exp && s.exp * 1000 <= Date.now()) {
      this.clear();
      return false;
    }
    return true;
  }

  logout(expired = false): void {
    this.clear();
    this.router.navigate(['/login'], expired ? { queryParams: { expired: 1 } } : {});
  }

  private start(res: any, username: string): void {
    const token: string | undefined = res?.token ?? res?.accessToken ?? res?.access_token ?? res?.jwt;
    if (!token) {
      throw new Error('The server signed you in but did not return a token.');
    }
    const claims = decodeJwt(token);
    const roles = toRoles(
      res?.roles ?? res?.role ?? res?.authorities ?? claims['roles'] ?? claims['role'] ?? claims['authorities'] ?? claims['scope'],
    );
    const session: Session = {
      token,
      username: res?.username ?? claims['sub'] ?? username,
      fullName: res?.fullName ?? claims['fullName'] ?? claims['name'],
      roles,
      exp: typeof claims['exp'] === 'number' ? claims['exp'] : undefined,
    };
    this.session.set(session);
    try {
      sessionStorage.setItem(STORAGE_KEY, JSON.stringify(session));
    } catch {
      /* storage unavailable: the session lives in memory only */
    }
  }

  private restore(): Session | null {
    try {
      const raw = sessionStorage.getItem(STORAGE_KEY);
      return raw ? (JSON.parse(raw) as Session) : null;
    } catch {
      return null;
    }
  }

  private clear(): void {
    this.session.set(null);
    try {
      sessionStorage.removeItem(STORAGE_KEY);
    } catch {
      /* ignore */
    }
  }
}
