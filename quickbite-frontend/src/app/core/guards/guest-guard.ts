import { CanActivateFn,Router} from '@angular/router';
import { Auth } from '../services/auth';
import { inject } from '@angular/core';

export const guestGuard: CanActivateFn = (route, state) => {

  const authservice = inject(Auth);
  const router = inject(Router);

  const token = authservice.getToken();
  const role = authservice.getRole();

  if (!token || authservice.isTokenexpired()) {
    authservice.clearsession();

    return true;
  }


  if(role === 'USER') {
    return router.createUrlTree(['/customer/dashboard']);
  }

  if(role === 'RESTAURANT_OWNER') {
    return router.createUrlTree(['/restaurant/dashboard']);
  }

  if(role === 'ADMIN') {
    return router.createUrlTree(['/admin/dashboard']);
  }

  return true;
};
