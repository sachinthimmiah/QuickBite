import { CanActivateFn, Router } from '@angular/router';
import { Auth } from '../services/auth';
import { inject } from '@angular/core';
export const roleGuard: CanActivateFn = (route, state) => {
  const authservice = inject(Auth);

  const router = inject(Router);

  const role = authservice.getRole();

  const token = authservice.getToken();

  if (!token) {
    return router.createUrlTree(['/login']);
  }

  const allowedRoles: string[] = route.data['roles'] ?? [];

  if (allowedRoles.includes(role ?? '')) {
    return true;
  }

  if (role === 'USER') {
    return router.createUrlTree(['/customer/dashboard']);
  }

  if (role === 'RESTAURANT_OWNER') {
    return router.createUrlTree(['/restaurant/dashboard']);
  }

  if (role === 'ADMIN') {
    return router.createUrlTree(['/admin/dashboard']);
  }

  return router.createUrlTree(['/login']);
};
