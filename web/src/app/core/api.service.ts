import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { environment } from '../../environments/environment';

@Injectable({ providedIn: 'root' })
export class ApiService {
  constructor(private http: HttpClient) {}

  get<T>(path: string, params?: Record<string, string | number | undefined>) {
    let httpParams = new HttpParams();
    if (params) {
      Object.entries(params).forEach(([k, v]) => {
        if (v !== undefined && v !== null && `${v}` !== '') {
          httpParams = httpParams.set(k, String(v));
        }
      });
    }
    return this.http.get<T>(`${environment.apiBase}${path}`, { params: httpParams });
  }

  post<T>(path: string, body: unknown = {}) {
    return this.http.post<T>(`${environment.apiBase}${path}`, body);
  }

  patch<T>(path: string, body: unknown) {
    return this.http.patch<T>(`${environment.apiBase}${path}`, body);
  }

  delete<T>(path: string) {
    return this.http.delete<T>(`${environment.apiBase}${path}`);
  }
}
