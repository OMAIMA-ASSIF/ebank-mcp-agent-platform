import { CanActivateFn, Router } from '@angular/router';
import { inject } from '@angular/core';
import { AuthService } from '../services/auth.service';

export const clientRoleGuard: CanActivateFn = async () => {
  const authService = inject(AuthService);
  const router = inject(Router);

  if (!authService.isAuthenticated()) {
    await authService.login(`${window.location.origin}/credit-requests`);
    return false;
  }

  return authService.hasRole('Client') || router.createUrlTree(['/access-denied']);
};
