import { HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { catchError, throwError } from 'rxjs';
import { API } from './api-base';
import { AuthService } from './auth.service';

/**
 * Adds the JWT to every API call except login, and signs the user out when the
 * server answers 401 or the token has already expired.
 */
export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const auth = inject(AuthService);
  const isApi = req.url.startsWith(API);
  const isLogin = req.url.endsWith('/auth/login');

  if (!isApi || isLogin) {
    return next(req);
  }

  const token = auth.token();
  if (token && !auth.valid()) {
    auth.logout(true);
    return throwError(() => new Error('Your session has expired. Sign in again.'));
  }

  const authed = token ? req.clone({ setHeaders: { Authorization: `Bearer ${token}` } }) : req;
  return next(authed).pipe(
    catchError((err) => {
      if (err?.status === 401) {
        auth.logout(true);
      }
      return throwError(() => err);
    }),
  );
};
