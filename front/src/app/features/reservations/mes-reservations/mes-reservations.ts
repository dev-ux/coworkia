import { Component, ElementRef, inject, signal, viewChild, viewChildren } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { MatDialog } from '@angular/material/dialog';
import { RouterLink } from '@angular/router';

import { Reservation, StatutReservation } from '../../../core/api/modeles';
import { versProbleme } from '../../../core/erreurs/probleme';
import { AnnonceurService } from '../../../shared/annonceur.service';
import { dateIso, heureLocale, libelleCreneau } from '../../../shared/creneau';
import { ReservationsService } from '../reservations.service';
import { ConfirmationAnnulation } from './confirmation-annulation';

const STATUTS: Record<StatutReservation, { libelle: string; symbole: string; classe: string }> = {
  CONFIRMEE: { libelle: 'Confirmée', symbole: '✓', classe: 'etat-libre' },
  TERMINEE: { libelle: 'Terminée', symbole: '●', classe: 'etat-inactif' },
  ANNULEE: { libelle: 'Annulée', symbole: '✕', classe: 'etat-complet' },
};

@Component({
  selector: 'app-mes-reservations',
  imports: [RouterLink],
  templateUrl: './mes-reservations.html',
  styleUrl: './mes-reservations.scss',
})
export class MesReservations {
  private readonly reservations = inject(ReservationsService);
  private readonly dialog = inject(MatDialog);
  private readonly annonceur = inject(AnnonceurService);

  private readonly titreAVenir = viewChild<ElementRef<HTMLElement>>('titreAVenir');
  private readonly boutonsAnnuler = viewChildren<ElementRef<HTMLButtonElement>>('boutonAnnuler');

  protected readonly statuts = STATUTS;
  protected readonly aVenir = rxResource({ stream: () => this.reservations.mesReservations(false) });
  protected readonly historique = rxResource({ stream: () => this.reservations.mesReservations(true) });
  protected readonly erreur = signal<string | null>(null);
  protected readonly annulationEnCours = signal<string | null>(null);

  /** « jeudi 7 janvier, de 9 h à 12 h 30 » à partir des instants de l'API. */
  protected libelle(r: Reservation): string {
    return libelleCreneau({ date: dateIso(new Date(r.debut)), debut: heureLocale(r.debut), fin: heureLocale(r.fin) });
  }

  protected demanderAnnulation(r: Reservation, index: number): void {
    const message = `La réservation du poste ${r.espaceCode} (salle ${r.zoneNom}), ${this.libelle(r)}, sera annulée et le poste rendu disponible.`;
    this.dialog
      .open<ConfirmationAnnulation, string, boolean>(ConfirmationAnnulation, { data: message, width: '32rem', maxWidth: '95vw' })
      .afterClosed()
      .subscribe((confirme) => {
        if (confirme) {
          this.annuler(r, index);
        }
      });
  }

  private annuler(r: Reservation, index: number): void {
    this.erreur.set(null);
    this.annulationEnCours.set(r.id);
    this.reservations.annuler(r.id).subscribe({
      next: () => {
        this.annulationEnCours.set(null);
        this.aVenir.update((liste) => liste?.filter((x) => x.id !== r.id));
        this.historique.reload();
        this.annonceur.annoncer(`Réservation du poste ${r.espaceCode} annulée.`);
        // La ligne a disparu : on place le focus sur la réservation suivante, sinon sur le titre de la section
        setTimeout(() => {
          const boutons = this.boutonsAnnuler();
          const suivant = boutons[Math.min(index, boutons.length - 1)];
          (suivant ?? this.titreAVenir())?.nativeElement.focus();
        });
      },
      error: (erreur: unknown) => {
        this.annulationEnCours.set(null);
        this.erreur.set(versProbleme(erreur).detail);
        this.aVenir.reload();
      },
    });
  }
}
