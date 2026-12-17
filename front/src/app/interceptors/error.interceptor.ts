import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { catchError, finalize, map, Observable, shareReplay, switchMap, throwError } from 'rxjs';
import { inject } from '@angular/core';
import { AuthService } from '../services/auth-service';
import { Router } from '@angular/router';

// partagé : si plusieurs requêtes reçoivent un 401 en même temps, un seul refresh part
let refreshing$: Observable<string> | null = null;

export const errorInterceptor: HttpInterceptorFn = (req, next) => {
  const authService = inject(AuthService);
  const router = inject(Router);

  return next(req).pipe(
    catchError((err: HttpErrorResponse) => {
      console.error(`[HTTP ${err.status}] ${req.method} ${req.url}`);

      if (err.status !== 401 || req.url.includes('/auth/') || !authService.getRefreshToken()) {
        if (err.status === 401 && !req.url.includes('/auth/')) {
          authService.logout();
          router.navigate(['/login']);
        }
        return throwError(() => err);
      }

      refreshing$ ??= authService.refresh().pipe(
        map(r => {
          authService.saveTokens(r.token, authService.getRefreshToken()!);
          return r.token;
        }),
        finalize(() => (refreshing$ = null)),
        shareReplay(1)
      );

      return refreshing$.pipe(
        switchMap(token =>
          next(req.clone({ setHeaders: { Authorization: `Bearer ${token}` } }))
        ),
        catchError(e => {
          authService.logout();
          router.navigate(['/login']);
          return throwError(() => e);
        })
      );
    })
  );
};
