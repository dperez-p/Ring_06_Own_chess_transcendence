import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

// Mirrors MfaSetupResponse in the backend.
export interface MfaSetup {
  secret: string;
  otpauthUri: string;
}

// REST calls to the two-factor endpoints (the auth interceptor adds the token).
@Injectable({ providedIn: 'root' })
export class MfaService {
  private http = inject(HttpClient);

  status(): Observable<{ enabled: boolean }> {
    return this.http.get<{ enabled: boolean }>('/api/mfa/status');
  }

  setup(): Observable<MfaSetup> {
    return this.http.post<MfaSetup>('/api/mfa/setup', {});
  }

  enable(code: string): Observable<{ recoveryCodes: string[] }> {
    return this.http.post<{ recoveryCodes: string[] }>('/api/mfa/enable', { code });
  }

  disable(password: string, code: string): Observable<void> {
    return this.http.post<void>('/api/mfa/disable', { password, code });
  }
}
