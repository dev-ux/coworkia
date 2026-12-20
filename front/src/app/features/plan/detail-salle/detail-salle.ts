import { Component, ElementRef, computed, inject, input, output, signal, viewChild } from '@angular/core';
import { Router } from '@angular/router';

import { Espace, ZoneDetail } from '../../../core/api/modeles';
import { Creneau, libelleCreneau } from '../../../shared/creneau';
import { ETATS_POSTE, POSTE_INACTIF, libelleEquipements, libellePostesLibres } from '../../../shared/libelles';

/**
 * Détail d'une salle : chaque poste est un bouton d'au moins 44 × 44 px (2.5.8)
 * dont le nom accessible (texte visible complété de texte réservé aux lecteurs d'écran)
 * donne tout ce qu'il faut savoir : « Poste AT-07, Libre, accessible PMR, équipements : écran, prise, lampe ».
 *
 * Un poste non réservable reste focalisable (aria-disabled plutôt que disabled) :
 * un utilisateur de lecteur d'écran peut ainsi parcourir tous les postes et comprendre
 * pourquoi l'un d'eux ne peut pas être choisi.
 */
@Component({
  selector: 'app-detail-salle',
  templateUrl: './detail-salle.html',
  styleUrl: './detail-salle.scss',
})
export class DetailSalle {
  private readonly router = inject(Router);

  readonly detail = input.required<ZoneDetail>();
  readonly creneau = input.required<Creneau>();
  readonly peutReserver = input(false);
  readonly fermer = output<void>();

  private readonly titre = viewChild.required<ElementRef<HTMLElement>>('titre');
  protected readonly message = signal<string | null>(null);
  protected readonly libelleCreneau = computed(() => libelleCreneau(this.creneau()));
  protected readonly libellePostesLibres = libellePostesLibres;

  /** Postes rangés comme dans la salle : une ligne par rangée. */
  protected readonly rangees = computed(() => {
    const rangees = new Map<number, Espace[]>();
    for (const poste of this.detail().espaces) {
      rangees.set(poste.planY, [...(rangees.get(poste.planY) ?? []), poste]);
    }
    return [...rangees.entries()].sort(([a], [b]) => a - b).map(([, postes]) => postes);
  });

  focaliserTitre(): void {
    this.titre().nativeElement.focus();
  }

  protected etat(poste: Espace) {
    return poste.actif ? ETATS_POSTE[poste.etat] : POSTE_INACTIF;
  }

  protected equipements(poste: Espace): string {
    return libelleEquipements(poste.equipements);
  }

  protected choisir(poste: Espace): void {
    this.message.set(null);
    if (!this.peutReserver()) {
      this.message.set('La réservation est réservée aux membres.');
      return;
    }
    if (!poste.reservable) {
      this.message.set(
        poste.actif
          ? `Le poste ${poste.code} n'est pas libre sur ce créneau. Choisissez un poste marqué « Libre ».`
          : `Le poste ${poste.code} est temporairement indisponible.`,
      );
      return;
    }
    const c = this.creneau();
    void this.router.navigate(['/reservations/nouvelle'], {
      queryParams: { espace: poste.id, date: c.date, debut: c.debut, fin: c.fin },
    });
  }
}
