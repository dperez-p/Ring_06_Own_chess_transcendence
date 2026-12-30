import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { catchError, throwError } from 'rxjs';

import { AuthService } from './auth.service';

// Runs for every HTTP request made with HttpClient.
export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const auth = inject(AuthService);
  const token = auth.token();

  // Requests are immutable, so we clone them to add the header.
  // Only our own API gets the token, never third-party URLs.
  const authReq =
    token && req.url.startsWith('/api/')
      ? req.clone({ setHeaders: { Authorization: `Bearer ${token}` } })
      : req;

  return next(authReq).pipe(
    catchError((err: HttpErrorResponse) => {
      // A 401 on a protected call means the session is gone: send the user to login.
      // Login and register are excluded: their 401/409 errors are shown in the form.
      const isAuthForm =
        req.url.startsWith('/api/auth/login') || req.url.startsWith('/api/auth/register');
      if (err.status === 401 && !isAuthForm) {
        auth.logout();
      }
      return throwError(() => err);
    }),
  );
};
