import { Component, ElementRef, OnInit, computed, effect, inject, input, signal, viewChild } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { FormsModule } from '@angular/forms';
import { Title } from '@angular/platform-browser';
import { RouterLink } from '@angular/router';

import { Espace, PosteAlternatif, Reservation } from '../../../core/api/modeles';
import { AuthService } from '../../../core/auth/auth.service';
import { versProbleme } from '../../../core/erreurs/probleme';
import { AnnonceurService } from '../../../shared/annonceur.service';
import { Creneau, HEURES, creneauParDefaut, libelleCreneau } from '../../../shared/creneau';
import { libelleEquipements, libellePostesLibres } from '../../../shared/libelles';
import { SelecteurCreneau } from '../../../shared/selecteur-creneau/selecteur-creneau';
import { PlanService } from '../../plan/plan.service';
import { ReservationsService } from '../reservations.service';

type Etape = 1 | 2 | 3 | 4;

const TITRES_ETAPES: Record<Etape, string> = {
  1: 'Choisir le créneau',
  2: 'Choisir le poste',
  3: 'Vérifier et confirmer',
  4: 'Réservation confirmée',
};

/**
 * Parcours de réservation en 3 étapes (créneau → poste → confirmation), conçu pour
 * limiter la charge cognitive : une décision par écran, un récapitulatif avant de valider,
 * et rien à ressaisir quand on revient en arrière (WCAG 3.3.7).
 *
 * Depuis le plan, le poste et le créneau sont déjà choisis : on arrive directement
 * au récapitulatif.
 */
@Component({
  selector: 'app-reserver',
  imports: [FormsModule, RouterLink, SelecteurCreneau],
  templateUrl: './reserver.html',
  styleUrl: './reserver.scss',
})
export class Reserver implements OnInit {
  private readonly auth = inject(AuthService);
  private readonly planService = inject(PlanService);
  private readonly reservations = inject(ReservationsService);
  private readonly annonceur = inject(AnnonceurService);
  private readonly titre = inject(Title);

  /** Paramètres d'URL venant du plan (liaison automatique par le routeur). */
  readonly espace = input<string>();
  readonly date = input<string>();
  readonly debut = input<string>();
  readonly fin = input<string>();

  private readonly titreEtape = viewChild<ElementRef<HTMLElement>>('titreEtape');
  private readonly premierPoste = viewChild<ElementRef<HTMLInputElement>>('premierPoste');

  protected readonly titresEtapes = TITRES_ETAPES;
  protected readonly numerosEtapes: Etape[] = [1, 2, 3];
  protected readonly etape = signal<Etape>(1);
  protected readonly creneau = signal<Creneau>(creneauParDefaut());
  protected readonly pmr = signal(false);
  protected readonly zoneCode = signal<string | null>(null);
  protected readonly posteId = signal<string | null>(null);

  protected readonly erreurPoste = signal<string | null>(null);
  protected readonly erreurServeur = signal<string | null>(null);
  protected readonly alternatives = signal<PosteAlternatif[]>([]);
  protected readonly envoiEnCours = signal(false);
  protected readonly reservation = signal<Reservation | null>(null);

  protected readonly libelleCreneau = computed(() => libelleCreneau(this.creneau()));
  protected readonly libelleEquipements = libelleEquipements;
  protected readonly libellePostesLibres = libellePostesLibres;

  /** Postes libres sur le créneau, chargés à partir de l'étape 2. */
  protected readonly disponibles = rxResource({
    params: () =>
      this.etape() >= 2 && this.etape() <= 3
        ? { site: this.auth.utilisateur()?.siteId ?? '', creneau: this.creneau(), pmr: this.pmr() }
        : undefined,
    stream: ({ params }) => this.planService.espaces(params.site, params.creneau, params.pmr, true),
  });

  protected readonly salles = computed(() => {
    const salles = new Map<string, { code: string; nom: string; postes: Espace[] }>();
    for (const poste of this.disponibles.value() ?? []) {
      const salle = salles.get(poste.zoneCode) ?? { code: poste.zoneCode, nom: poste.zoneNom, postes: [] };
      salle.postes.push(poste);
      salles.set(poste.zoneCode, salle);
    }
    return [...salles.values()];
  });

  protected readonly salleChoisie = computed(
    () => this.salles().find((s) => s.code === this.zoneCode()) ?? this.salles()[0] ?? null,
  );

  protected readonly posteChoisi = computed(
    () => (this.disponibles.value() ?? []).find((p) => p.id === this.posteId()) ?? null,
  );

  constructor() {
    // À chaque étape : titre de page mis à jour et focus sur le titre de l'étape (repère pour le lecteur d'écran)
    effect(() => {
      const etape = this.etape();
      this.titre.setTitle(
        etape === 4
          ? 'Réservation confirmée – Coworkia'
          : `Réserver – étape ${etape} sur 3 : ${TITRES_ETAPES[etape]} – Coworkia`,
      );
      setTimeout(() => this.titreEtape()?.nativeElement.focus());
    });

    // Arrivée depuis le plan : si le poste n'est plus libre entre-temps, on repasse au choix du poste
    effect(() => {
      if (this.etape() === 3 && this.disponibles.hasValue() && !this.disponibles.isLoading() && !this.posteChoisi()) {
        this.erreurPoste.set("Le poste choisi n'est plus libre sur ce créneau. Choisissez-en un autre.");
        this.etape.set(2);
      }
    });
  }

  ngOnInit(): void {
    const { espace, date, debut, fin } = { espace: this.espace(), date: this.date(), debut: this.debut(), fin: this.fin() };
    if (date && /^\d{4}-\d{2}-\d{2}$/.test(date) && debut && fin && HEURES.includes(debut) && HEURES.includes(fin) && fin > debut) {
      this.creneau.set({ date, debut, fin });
      if (espace) {
        this.posteId.set(espace);
        this.etape.set(3);
      }
    }
  }

  protected allerA(etape: Etape): void {
    this.erreurServeur.set(null);
    this.alternatives.set([]);
    if (etape === 2) {
      this.disponibles.reload(); // les postes libres ont pu changer depuis le dernier affichage
    }
    this.etape.set(etape);
  }

  protected validerCreneau(): void {
    this.erreurPoste.set(null);
    this.allerA(2);
  }

  protected changerSalle(code: string): void {
    this.zoneCode.set(code);
    this.posteId.set(null);
  }

  protected validerPoste(): void {
    if (!this.posteChoisi()) {
      this.erreurPoste.set('Choisissez un poste dans la liste.');
      this.premierPoste()?.nativeElement.focus();
      return;
    }
    this.erreurPoste.set(null);
    this.allerA(3);
  }

  protected confirmer(): void {
    const poste = this.posteChoisi();
    if (!poste || this.envoiEnCours()) {
      return;
    }
    this.erreurServeur.set(null);
    this.alternatives.set([]);
    this.envoiEnCours.set(true);
    this.reservations.reserver(poste.id, this.creneau()).subscribe({
      next: (reservation) => {
        this.envoiEnCours.set(false);
        this.reservation.set(reservation);
        this.etape.set(4);
        this.annonceur.annoncer(`Réservation confirmée : poste ${reservation.espaceCode}, ${this.libelleCreneau()}.`);
      },
      error: (erreur: unknown) => {
        this.envoiEnCours.set(false);
        const probleme = versProbleme(erreur);
        this.erreurServeur.set(probleme.detail);
        this.alternatives.set(probleme.alternatives ?? []);
      },
    });
  }

  /** Choix d'un poste proposé après un conflit : on reste sur le récapitulatif, mis à jour. */
  protected choisirAlternative(alternative: PosteAlternatif): void {
    this.posteId.set(alternative.espaceId);
    this.erreurServeur.set(null);
    this.alternatives.set([]);
    this.annonceur.annoncer(`Poste ${alternative.code} sélectionné. Vérifiez le récapitulatif puis confirmez.`);
    setTimeout(() => this.titreEtape()?.nativeElement.focus());
  }
}
