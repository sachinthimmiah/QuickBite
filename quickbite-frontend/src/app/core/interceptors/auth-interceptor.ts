import { HttpInterceptorFn } from '@angular/common/http';
import { Auth } from '../services/auth';
import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { catchError, throwError } from 'rxjs';

export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const authservice = inject(Auth);
  const router = inject(Router);

  const token = authservice.getToken();

  const quitebiteapi = req.url.startsWith('/api/');

  const ispublicApi = [
    '/api/users/login',
    '/api/users/register',
    '/api/users/forgot-pass',
    '/api/users/reset-pass',
  ].some((path) => req.url.split('?')[0] === path);

  if (token && quitebiteapi && !ispublicApi) {
    const authreq = req.clone({
      setHeaders: {
        Authorization: `Bearer ${token}`,
      },
    });

    return next(authreq).pipe(
      catchError((error) => {
        if (error.status === 401 && authservice.getToken() === token) {
          authservice.clearsession();
          router.navigate(['/login']);
        }

        return throwError(() => error);
      }),
    );
  }

  return next(req);
};
