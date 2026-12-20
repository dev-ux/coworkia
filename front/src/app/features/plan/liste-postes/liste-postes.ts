import { Component, computed, inject, input, signal } from '@angular/core';
import { Router } from '@angular/router';

import { Espace } from '../../../core/api/modeles';
import { Creneau, libelleCreneau } from '../../../shared/creneau';
import { ETATS_POSTE, POSTE_INACTIF, libelleEquipements } from '../../../shared/libelles';

type Colonne = 'salle' | 'poste' | 'etat' | 'pmr';
type Sens = 'ascending' | 'descending';

const ORDRE_ETAT = { LIBRE: 0, RESERVE: 1, OCCUPE: 2 } as const;

/**
 * Vue liste : alternative textuelle complète au plan graphique (RGAA 1.x et 5.x).
 * Même source de données que le plan, donc exactement les mêmes informations.
 * Tableau de données avec légende, en-têtes th scope="col" et tri au clavier
 * (boutons dans les en-têtes, état du tri exposé par aria-sort).
 */
@Component({
  selector: 'app-liste-postes',
  templateUrl: './liste-postes.html',
  styleUrl: './liste-postes.scss',
})
export class ListePostes {
  private readonly router = inject(Router);

  readonly espaces = input.required<Espace[]>();
  readonly creneau = input.required<Creneau>();
  readonly peutReserver = input(false);

  protected readonly tri = signal<{ colonne: Colonne; sens: Sens }>({ colonne: 'salle', sens: 'ascending' });
  protected readonly libelleCreneau = computed(() => libelleCreneau(this.creneau()));
  protected readonly libelleEquipements = libelleEquipements;

  protected readonly colonnes: { cle: Colonne; libelle: string }[] = [
    { cle: 'salle', libelle: 'Salle' },
    { cle: 'poste', libelle: 'Poste' },
    { cle: 'etat', libelle: 'État' },
    { cle: 'pmr', libelle: 'Accessible PMR' },
  ];

  protected readonly lignes = computed(() => {
    const { colonne, sens } = this.tri();
    const facteur = sens === 'ascending' ? 1 : -1;
    const cle = (e: Espace): string | number => {
      switch (colonne) {
        case 'salle':
          return `${e.zoneNom}-${String(e.numero).padStart(3, '0')}`;
        case 'poste':
          return e.code;
        case 'etat':
          return e.actif ? ORDRE_ETAT[e.etat] : 3;
        case 'pmr':
          return e.accessiblePmr ? 0 : 1;
      }
    };
    return [...this.espaces()].sort((a, b) => (cle(a) < cle(b) ? -1 : cle(a) > cle(b) ? 1 : 0) * facteur);
  });

  protected trier(colonne: Colonne): void {
    this.tri.update((t) => ({
      colonne,
      sens: t.colonne === colonne && t.sens === 'ascending' ? 'descending' : 'ascending',
    }));
  }

  protected ariaSort(colonne: Colonne): Sens | 'none' {
    return this.tri().colonne === colonne ? this.tri().sens : 'none';
  }

  protected etat(poste: Espace) {
    return poste.actif ? ETATS_POSTE[poste.etat] : POSTE_INACTIF;
  }

  protected reserver(poste: Espace): void {
    const c = this.creneau();
    void this.router.navigate(['/reservations/nouvelle'], {
      queryParams: { espace: poste.id, date: c.date, debut: c.debut, fin: c.fin },
    });
  }
}
