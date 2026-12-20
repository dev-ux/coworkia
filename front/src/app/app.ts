import { Component, ElementRef, inject, viewChild } from '@angular/core';
import { NavigationEnd, Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { filter, skip } from 'rxjs';

import { AuthService } from './core/auth/auth.service';

const LIBELLES_ROLES = { MEMBRE: 'membre', GESTIONNAIRE: 'gestionnaire', ADMIN: 'administrateur' } as const;

/**
 * Coquille de l'application : liens d'évitement, en-tête, navigation et zone principale.
 * Structure en régions (banner, navigation, main) pour les lecteurs d'écran (RGAA 12.6).
 */
@Component({
  selector: 'app-root',
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  templateUrl: './app.html',
  styleUrl: './app.scss',
})
export class App {
  protected readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  private readonly contenu = viewChild.required<ElementRef<HTMLElement>>('contenu');

  protected readonly libellesRoles = LIBELLES_ROLES;

  constructor() {
    // Après chaque changement de page (sauf le premier affichage), le focus va sur le titre
    // de la nouvelle page : sinon il resterait sur le lien cliqué, qui n'existe peut-être plus.
    this.router.events
      .pipe(
        filter((e) => e instanceof NavigationEnd),
        skip(1),
        takeUntilDestroyed(),
      )
      .subscribe(() => setTimeout(() => this.focaliserContenu()));
  }

  /**
   * Lien d'évitement : un simple href="#contenu" ferait naviguer le routeur vers la racine
   * à cause de <base href="/">, on déplace donc le focus nous-mêmes.
   */
  protected allerAuContenu(evenement: Event): void {
    evenement.preventDefault();
    this.focaliserContenu();
  }

  private focaliserContenu(): void {
    const main = this.contenu().nativeElement;
    const titre = main.querySelector<HTMLElement>('h1');
    const cible = titre ?? main;
    if (titre && !titre.hasAttribute('tabindex')) {
      titre.setAttribute('tabindex', '-1');
    }
    cible.focus();
  }
}
