import { HttpClient } from '@angular/common/http';
import { Injectable, computed, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { Observable, catchError, finalize, map, of, shareReplay, tap } from 'rxjs';

import { JetonReponse, Role, UtilisateurConnecte } from '../api/modeles';

/**
 * Session de l'utilisateur.
 *
 * Le jeton d'accès (15 min) est gardé uniquement en mémoire, jamais dans le
 * localStorage où un script injecté pourrait le lire (XSS). Le refresh token est
 * dans un cookie HttpOnly posé par l'API : le JavaScript n'y a pas accès, le
 * navigateur l'envoie seul sur /api/auth/refresh. Après un rechargement de page,
 * la session est donc restaurée par un simple appel à /refresh.
 */
@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly router = inject(Router);

  private jetonAcces: string | null = null;
  private rafraichissementEnCours: Observable<string | null> | null = null;

  private readonly _utilisateur = signal<UtilisateurConnecte | null>(null);
  readonly utilisateur = this._utilisateur.asReadonly();
  readonly connecte = computed(() => this._utilisateur() !== null);
  readonly role = computed(() => this._utilisateur()?.role ?? null);
  readonly estGestionnaire = computed(() => this.role() === 'GESTIONNAIRE' || this.role() === 'ADMIN');

  get jeton(): string | null {
    return this.jetonAcces;
  }

  connecter(email: string, motDePasse: string): Observable<UtilisateurConnecte> {
    return this.http
      .post<JetonReponse>('/api/auth/login', { email, motDePasse })
      .pipe(map((reponse) => this.ouvrirSession(reponse)));
  }

  /**
   * Renouvelle le jeton d'accès avec le cookie refresh.
   * Si plusieurs requêtes reçoivent un 401 en même temps, un seul appel /refresh
   * part : les autres attendent son résultat (le refresh token est à usage unique).
   */
  rafraichir(): Observable<string | null> {
    if (!this.rafraichissementEnCours) {
      this.rafraichissementEnCours = this.http.post<JetonReponse>('/api/auth/refresh', {}).pipe(
        map((reponse) => {
          this.ouvrirSession(reponse);
          return reponse.accessToken;
        }),
        catchError(() => {
          this.fermerSession();
          return of(null);
        }),
        finalize(() => (this.rafraichissementEnCours = null)),
        shareReplay(1),
      );
    }
    return this.rafraichissementEnCours;
  }

  /** Au démarrage : tente de restaurer la session à partir du cookie, sans erreur si absent. */
  restaurerSession(): Observable<boolean> {
    return this.rafraichir().pipe(map((jeton) => jeton !== null));
  }

  deconnecter(): void {
    this.http
      .post('/api/auth/logout', {})
      .pipe(catchError(() => of(null)))
      .subscribe(() => {
        this.fermerSession();
        void this.router.navigate(['/connexion']);
      });
  }

  /** Session expirée côté serveur : on repart sur la page de connexion en gardant la page demandée. */
  sessionExpiree(urlDemandee: string): void {
    this.fermerSession();
    void this.router.navigate(['/connexion'], { queryParams: { retour: urlDemandee, expiree: 1 } });
  }

  aLUnDesRoles(roles: Role[]): boolean {
    const role = this.role();
    return role !== null && roles.includes(role);
  }

  private ouvrirSession(reponse: JetonReponse): UtilisateurConnecte {
    this.jetonAcces = reponse.accessToken;
    this._utilisateur.set(reponse.utilisateur);
    return reponse.utilisateur;
  }

  private fermerSession(): void {
    this.jetonAcces = null;
    this._utilisateur.set(null);
  }
}
