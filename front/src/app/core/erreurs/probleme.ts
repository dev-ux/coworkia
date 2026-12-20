import { HttpErrorResponse } from '@angular/common/http';

import { Probleme } from '../api/modeles';

/**
 * Transforme une erreur HTTP en Probleme affichable.
 * L'API renvoie déjà des messages rédigés pour l'utilisateur (RFC 9457) ;
 * on prévoit seulement les cas où elle n'a pas pu répondre.
 */
export function versProbleme(erreur: unknown): Probleme {
  if (erreur instanceof HttpErrorResponse) {
    const corps = erreur.error as Partial<Probleme> | null;
    if (corps && typeof corps === 'object' && corps.detail) {
      return { status: erreur.status, title: corps.title ?? '', detail: corps.detail, ...corps } as Probleme;
    }
    if (erreur.status === 0) {
      return {
        status: 0,
        title: 'Serveur injoignable',
        detail: 'Le serveur ne répond pas. Vérifiez votre connexion puis réessayez.',
      };
    }
  }
  return {
    status: 500,
    title: 'Erreur',
    detail: 'Une erreur inattendue est survenue. Réessayez plus tard.',
  };
}
