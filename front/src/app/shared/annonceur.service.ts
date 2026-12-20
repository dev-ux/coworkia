import { LiveAnnouncer } from '@angular/cdk/a11y';
import { Injectable, OnDestroy, inject } from '@angular/core';

const INTERVALLE_MIN_MS = 5000;

/**
 * Annonces pour les lecteurs d'écran (région aria-live="polite" du CDK), sans déplacer le focus.
 *
 * Les mises à jour temps réel peuvent arriver en rafale : on n'annonce pas plus d'une fois
 * toutes les 5 secondes, en regroupant les messages reçus entre-temps (WCAG 4.1.3,
 * et confort des utilisateurs de lecteur d'écran).
 */
@Injectable({ providedIn: 'root' })
export class AnnonceurService implements OnDestroy {
  private readonly announcer = inject(LiveAnnouncer);
  private enAttente: string[] = [];
  private derniereAnnonce = 0;
  private minuteur: ReturnType<typeof setTimeout> | null = null;

  /** Annonce immédiate (résultat d'une action de l'utilisateur). */
  annoncer(message: string): void {
    void this.announcer.announce(message, 'polite');
  }

  /** Annonce d'un changement extérieur (temps réel), regroupée et limitée en fréquence. */
  signalerChangement(message: string): void {
    this.enAttente.push(message);
    if (this.minuteur) {
      return;
    }
    const attente = Math.max(0, this.derniereAnnonce + INTERVALLE_MIN_MS - Date.now());
    this.minuteur = setTimeout(() => this.vider(), attente);
  }

  ngOnDestroy(): void {
    if (this.minuteur) {
      clearTimeout(this.minuteur);
    }
  }

  private vider(): void {
    const messages = this.enAttente;
    this.enAttente = [];
    this.minuteur = null;
    this.derniereAnnonce = Date.now();
    const texte = messages.length === 1 ? messages[0] : `${messages.length} postes ont changé d'état. Dernier : ${messages.at(-1)}`;
    void this.announcer.announce(texte, 'polite');
  }
}
