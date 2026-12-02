import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams, HttpResponse } from '@angular/common/http';
import { Observable, map } from 'rxjs';
import { API } from './api-base';

/** Lists come back as a plain array, or as a Spring page with a `content` array. */
export function unwrap(res: any): any[] {
  if (Array.isArray(res)) return res;
  if (res && Array.isArray(res.content)) return res.content;
  if (res && Array.isArray(res.data)) return res.data;
  return [];
}

export function errorMessage(err: any, fallback = 'Something went wrong. Try again.'): string {
  if (err instanceof Error && !(err as any).status && err.message) {
    return err.message;
  }
  const body = err?.error;
  if (typeof body === 'string' && body.trim()) {
    return body.length > 220 ? fallback : body;
  }
  if (body?.message && typeof body.message === 'string') return body.message;
  if (body?.errors && typeof body.errors === 'object') {
    const items = Array.isArray(body.errors)
      ? body.errors.map((e: any) => e?.defaultMessage ?? e?.message ?? String(e))
      : Object.values(body.errors).map(String);
    if (items.length) return items.join(', ');
  }
  if (typeof body?.error === 'string' && body.error !== 'Forbidden') return body.error;

  switch (err?.status) {
    case 0:
      return 'Cannot reach the server. Check that the backend is running on port 8080.';
    case 400:
      return 'The server rejected these details. Check the form and try again.';
    case 401:
      return 'Your session has ended. Sign in again.';
    case 403:
      return 'You do not have permission to do this, or the server rejected the request.';
    case 404:
      return 'That record was not found.';
    case 409:
      return 'A record with the same unique value already exists.';
    case 413:
      return 'The file is too large. The limit is 10 MB.';
    default:
      return fallback;
  }
}

@Injectable({ providedIn: 'root' })
export class ApiService {
  private http = inject(HttpClient);

  private url(path: string): string {
    return `${API}/${path}`;
  }

  list(path: string, params: Record<string, string | number | null | undefined> = {}): Observable<any[]> {
    let query = new HttpParams();
    for (const [key, value] of Object.entries(params)) {
      if (value !== null && value !== undefined && value !== '') {
        query = query.set(key, String(value));
      }
    }
    return this.http.get<any>(this.url(path), { params: query }).pipe(map(unwrap));
  }

  get(path: string, id: string | number): Observable<any> {
    return this.http.get<any>(`${this.url(path)}/${id}`);
  }

  create(path: string, body: unknown): Observable<any> {
    return this.http.post<any>(this.url(path), body);
  }

  update(path: string, id: string | number, body: unknown): Observable<any> {
    return this.http.put<any>(`${this.url(path)}/${id}`, body);
  }

  patch(path: string, body: unknown): Observable<any> {
    return this.http.patch<any>(this.url(path), body);
  }

  remove(path: string, id: string | number): Observable<void> {
    return this.http.delete<void>(`${this.url(path)}/${id}`);
  }

  /** GET with query parameters, returning the JSON body as it is (not a list). */
  query(path: string, params: Record<string, string | number | null | undefined> = {}): Observable<any> {
    return this.http.get<any>(this.url(path), { params: this.toParams(params) });
  }

  /** Downloads a file from a GET endpoint that takes query parameters. */
  downloadQuery(path: string, params: Record<string, string | number | null | undefined> = {}): Observable<HttpResponse<Blob>> {
    return this.http.get(this.url(path), { params: this.toParams(params), responseType: 'blob', observe: 'response' });
  }

  private toParams(params: Record<string, string | number | null | undefined>): HttpParams {
    let query = new HttpParams();
    for (const [key, value] of Object.entries(params)) {
      if (value !== null && value !== undefined && value !== '') {
        query = query.set(key, String(value));
      }
    }
    return query;
  }

  upload(path: string, form: FormData): Observable<any> {
    return this.http.post<any>(this.url(path), form);
  }

  download(path: string): Observable<HttpResponse<Blob>> {
    return this.http.get(this.url(path), { responseType: 'blob', observe: 'response' });
  }
}
