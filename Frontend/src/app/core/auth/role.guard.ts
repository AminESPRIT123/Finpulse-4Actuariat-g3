import { inject } from '@angular/core';
import { CanMatchFn, Router } from '@angular/router';
import { AuthService, Role } from './auth.service';

/**
 * Réserve une route à certains rôles :
 *   { path: 'admin', canMatch: [roleGuard], data: { roles: ['ADMIN'] }, ... }
 */
export const roleGuard: CanMatchFn = (route) => {
  const roles = (route.data?.['roles'] ?? []) as Role[];
  const auth = inject(AuthService);
  if (roles.length === 0 || roles.some((r) => auth.hasRole(r))) {
    return true;
  }
  return inject(Router).createUrlTree(['/dashboard']);
};
