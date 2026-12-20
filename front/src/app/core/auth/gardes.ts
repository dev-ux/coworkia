import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';

import { Role } from '../api/modeles';
import { AuthService } from './auth.service';

/** Page réservée aux utilisateurs connectés ; sinon, connexion puis retour à la page demandée. */
export const connecteGarde: CanActivateFn = (_route, etat) => {
  const auth = inject(AuthService);
  return auth.connecte() || inject(Router).createUrlTree(['/connexion'], { queryParams: { retour: etat.url } });
};

/**
 * Page réservée à certains rôles. Ce contrôle sert seulement à l'ergonomie :
 * la vraie protection est faite par l'API (403).
 */
export function roleGarde(...roles: Role[]): CanActivateFn {
  return () => {
    const auth = inject(AuthService);
    return auth.aLUnDesRoles(roles) || inject(Router).createUrlTree(['/plan']);
  };
}

/** La page de connexion n'a pas de sens pour un utilisateur déjà connecté. */
export const nonConnecteGarde: CanActivateFn = () => {
  const auth = inject(AuthService);
  return !auth.connecte() || inject(Router).createUrlTree(['/plan']);
};
