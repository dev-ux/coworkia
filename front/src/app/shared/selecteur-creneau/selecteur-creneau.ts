import { Component, computed, model } from '@angular/core';
import { FormsModule } from '@angular/forms';

import { Creneau, DUREE_MAX_HEURES, HEURES, dateIso, heureLisible } from '../creneau';

/**
 * Choix du créneau : jour, heure de début, heure de fin.
 * Champs natifs, étiquetés et regroupés dans un fieldset avec une légende (RGAA 11.5 et 11.6).
 * Les heures de fin proposées sont toujours après le début et à 10 h au plus :
 * l'utilisateur ne peut pas saisir un créneau invalide.
 */
@Component({
  selector: 'app-selecteur-creneau',
  imports: [FormsModule],
  templateUrl: './selecteur-creneau.html',
  styleUrl: './selecteur-creneau.scss',
})
export class SelecteurCreneau {
  readonly creneau = model.required<Creneau>();

  protected readonly aujourdhui = dateIso(new Date());
  protected readonly heuresDebut = HEURES.slice(0, -1);
  protected readonly heuresFin = computed(() => {
    const debut = this.creneau().debut;
    const max = this.ajouterHeures(debut, DUREE_MAX_HEURES);
    return HEURES.filter((h) => h > debut && h <= max);
  });
  protected readonly heureLisible = heureLisible;

  protected changerDate(date: string): void {
    if (date) {
      this.creneau.update((c) => ({ ...c, date }));
    }
  }

  protected changerDebut(debut: string): void {
    this.creneau.update((c) => {
      const max = this.ajouterHeures(debut, DUREE_MAX_HEURES);
      // On garde la fin si elle reste valide, sinon on propose une heure plus tard
      const fin = c.fin > debut && c.fin <= max ? c.fin : (HEURES.find((h) => h > debut && h >= this.ajouterHeures(debut, 1)) ?? HEURES.at(-1)!);
      return { ...c, debut, fin };
    });
  }

  protected changerFin(fin: string): void {
    this.creneau.update((c) => ({ ...c, fin }));
  }

  private ajouterHeures(hhmm: string, heures: number): string {
    const [h, m] = hhmm.split(':').map(Number);
    return `${String(h + heures).padStart(2, '0')}:${String(m).padStart(2, '0')}`;
  }
}
