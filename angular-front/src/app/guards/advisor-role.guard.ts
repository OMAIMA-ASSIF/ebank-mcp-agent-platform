import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService } from '../services/auth.service';

export const advisorRoleGuard: CanActivateFn = async () => {
  const authService = inject(AuthService);
  const router = inject(Router);

  if (!authService.isAuthenticated()) {
    await authService.login(`${window.location.origin}/advisor/credit-requests`);
    return false;
  }

  return authService.hasRole('Conseiller') || router.createUrlTree(['/access-denied']);
};
