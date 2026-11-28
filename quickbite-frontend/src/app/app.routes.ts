import { Routes } from '@angular/router';
import { authGuard } from './core/guards/auth-guard';
import { roleGuard } from './core/guards/role-guard';
import { guestGuard } from './core/guards/guest-guard';

export const routes: Routes = [
  {
    path: 'login',
    canActivate: [guestGuard],
    loadComponent: () => import('./features/auth/login/login').then((s) => s.Login),
  },
  {
    path: '',
    redirectTo: 'login',
    pathMatch: 'full',
  },
  {
    path: 'customer/dashboard',
    canActivate: [authGuard, roleGuard],
    data: { roles: ['USER'] },
    loadComponent: () => import('./features/customer/dashboard/dashboard').then((s) => s.Dashboard),
  },
  {
    path: 'admin/dashboard',
    canActivate: [authGuard, roleGuard],
    data: { roles: ['ADMIN'] },
    loadComponent: () => import('./features/admin/dashboard/dashboard').then((s) => s.Dashboard),
  },
  {
    path: 'restaurant/dashboard',
    canActivate: [authGuard, roleGuard],
    data: { roles: ['RESTAURANT_OWNER'] },
    loadComponent: () =>
      import('./features/restaurant/dashboard/dashboard').then((s) => s.Dashboard),
  },
  {
    path: 'register',
    canActivate: [guestGuard],
    loadComponent: () => import('./features/auth/register/register').then((s) => s.Register),
  },
  {
    path: 'forgot-password',
    canActivate: [guestGuard],
    loadComponent: () =>
      import('./features/auth/forgot-password/forgot-password').then((m) => m.ForgotPassword),
  },
  {
    path: 'reset-password',
    canActivate: [guestGuard],
    loadComponent: () =>
      import('./features/auth/reset-password/reset-password').then((m) => m.ResetPassword),
  },
  {
    path: 'customer/restaurant/:id',
    canActivate: [authGuard, roleGuard],
    data: { roles: ['USER'] },
    loadComponent: () =>
      import('./features/customer/restaurant-details/restaurant-details').then(
        (m) => m.RestaurantDetails,
      ),
  },
  {
    path: 'customer/cart',
    canActivate: [authGuard, roleGuard],
    data: { roles: ['USER'] },
    loadComponent: () => import('./features/customer/cart/cart').then((m) => m.Cart),
  },
  {
    path: 'customer/checkout',
    canActivate: [authGuard, roleGuard],
    data: { roles: ['USER'] },
    loadComponent: () => import('./features/customer/checkout/checkout').then((m) => m.Checkout),
  },
  {
    path: 'customer/orders',
    canActivate: [authGuard, roleGuard],
    data: { roles: ['USER'] },
    loadComponent: () =>
      import('./features/customer/order-history/order-history').then((m) => m.OrderHistory),
  },
  {
    path: 'customer/profile',
    canActivate: [authGuard, roleGuard],
    data: { roles: ['USER'] },
    loadComponent: () => import('./features/customer/profile/profile').then((m) => m.Profile),
  },
];
