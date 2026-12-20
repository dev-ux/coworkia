import { HttpErrorResponse, HttpInterceptorFn, HttpRequest } from '@angular/common/http';
import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { catchError, switchMap, throwError } from 'rxjs';

import { AuthService } from './auth.service';

/** Routes d'authentification : pas de jeton, et pas de tentative de rafraîchissement sur 401. */
const ROUTES_AUTH = ['/api/auth/login', '/api/auth/refresh', '/api/auth/logout'];

/**
 * Ajoute "Authorization: Bearer ..." aux appels de l'API.
 * Sur un 401 (jeton expiré), rafraîchit le jeton une fois puis rejoue la requête ;
 * si le rafraîchissement échoue, renvoie vers la page de connexion.
 */
export const authInterceptor: HttpInterceptorFn = (requete, suivant) => {
  if (!requete.url.startsWith('/api/') || ROUTES_AUTH.includes(requete.url)) {
    return suivant(requete);
  }

  const auth = inject(AuthService);
  const router = inject(Router);

  return suivant(avecJeton(requete, auth.jeton)).pipe(
    catchError((erreur: unknown) => {
      if (!(erreur instanceof HttpErrorResponse) || erreur.status !== 401) {
        return throwError(() => erreur);
      }
      return auth.rafraichir().pipe(
        switchMap((nouveauJeton) => {
          if (!nouveauJeton) {
            auth.sessionExpiree(router.url);
            return throwError(() => erreur);
          }
          return suivant(avecJeton(requete, nouveauJeton));
        }),
      );
    }),
  );
};

function avecJeton(requete: HttpRequest<unknown>, jeton: string | null): HttpRequest<unknown> {
  return jeton ? requete.clone({ setHeaders: { Authorization: `Bearer ${jeton}` } }) : requete;
}
