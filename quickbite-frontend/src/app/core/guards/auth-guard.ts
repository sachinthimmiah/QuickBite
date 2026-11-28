import { CanActivateFn,Router } from '@angular/router';
import {Auth} from '../services/auth'
import { inject } from '@angular/core'

export const authGuard: CanActivateFn = (route, state) => {

  const authservice = inject(Auth);
  const router = inject(Router);

  const token = authservice.getToken();


  if(!token || authservice.isTokenexpired()) {
    

    authservice.clearsession();

  return router.createUrlTree(['/login']);
  }

return true
};
