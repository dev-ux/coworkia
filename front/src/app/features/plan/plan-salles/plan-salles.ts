import { Component, ElementRef, input, output, viewChildren } from '@angular/core';

import { Zone } from '../../../core/api/modeles';
import { ETATS_ZONE, libellePostesLibres } from '../../../shared/libelles';

/**
 * Plan du site : une salle = un bouton, disposé comme sur le plan réel (grille 4 × 2).
 *
 * Clavier (WCAG 2.1.1) : une seule tabulation pour entrer dans le plan (tabindex mobile),
 * puis les flèches pour passer de salle en salle, Début / Fin pour la première / dernière,
 * Entrée ou Espace pour ouvrir la salle.
 */
@Component({
  selector: 'app-plan-salles',
  templateUrl: './plan-salles.html',
  styleUrl: './plan-salles.scss',
})
export class PlanSalles {
  readonly zones = input.required<Zone[]>();
  readonly zoneActive = input<string | null>(null);
  readonly ouvrir = output<Zone>();

  private readonly boutons = viewChildren<ElementRef<HTMLButtonElement>>('bouton');
  protected indexFocus = 0;

  protected readonly etats = ETATS_ZONE;
  protected readonly libellePostesLibres = libellePostesLibres;

  /** Redonne le focus au bouton d'une salle (au retour du détail). */
  focaliser(zoneId: string): void {
    const index = this.zones().findIndex((z) => z.id === zoneId);
    if (index >= 0) {
      this.deplacerFocus(index);
    }
  }

  protected clavier(evenement: KeyboardEvent, index: number): void {
    const nb = this.zones().length;
    const colonnes = window.matchMedia('(min-width: 48rem)').matches ? 4 : 2;
    const cibles: Record<string, number> = {
      ArrowRight: (index + 1) % nb,
      ArrowLeft: (index - 1 + nb) % nb,
      ArrowDown: Math.min(index + colonnes, nb - 1),
      ArrowUp: Math.max(index - colonnes, 0),
      Home: 0,
      End: nb - 1,
    };
    if (evenement.key in cibles) {
      evenement.preventDefault();
      this.deplacerFocus(cibles[evenement.key]);
    }
  }

  private deplacerFocus(index: number): void {
    this.indexFocus = index;
    this.boutons()[index]?.nativeElement.focus();
  }
}
