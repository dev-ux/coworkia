import { DatePipe } from '@angular/common';
import { Component, computed, effect, inject, signal, viewChild } from '@angular/core';
import { rxResource, takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormsModule } from '@angular/forms';
import { MatButtonToggleModule } from '@angular/material/button-toggle';
import { filter } from 'rxjs';

import { MessageOccupation } from '../../core/api/modeles';
import { AuthService } from '../../core/auth/auth.service';
import { versProbleme } from '../../core/erreurs/probleme';
import { TempsReelService } from '../../core/temps-reel/temps-reel.service';
import { AnnonceurService } from '../../shared/annonceur.service';
import { Creneau, chevauche, creneauParDefaut, heureLisible, heureLocale } from '../../shared/creneau';
import { SelecteurCreneau } from '../../shared/selecteur-creneau/selecteur-creneau';
import { DetailSalle } from './detail-salle/detail-salle';
import { ListePostes } from './liste-postes/liste-postes';
import { PlanSalles } from './plan-salles/plan-salles';
import { PlanService } from './plan.service';

type Vue = 'plan' | 'liste';

const LIBELLES_MESSAGE: Record<MessageOccupation['type'], string> = {
  RESERVATION_CREEE: 'réservé',
  RESERVATION_ANNULEE: 'libéré',
  POSTE_ACTIVE: 'de nouveau disponible',
  POSTE_DESACTIVE: 'rendu indisponible',
};

/**
 * Écran principal : plan du site et vue liste équivalente, pour un créneau donné,
 * mis à jour en direct quand un autre utilisateur réserve ou annule.
 */
@Component({
  selector: 'app-plan',
  imports: [FormsModule, MatButtonToggleModule, DatePipe, SelecteurCreneau, PlanSalles, DetailSalle, ListePostes],
  templateUrl: './plan.html',
  styleUrl: './plan.scss',
})
export class Plan {
  private readonly planService = inject(PlanService);
  private readonly auth = inject(AuthService);
  private readonly annonceur = inject(AnnonceurService);

  private readonly planSalles = viewChild(PlanSalles);
  private readonly detailSalle = viewChild(DetailSalle);

  protected readonly creneau = signal<Creneau>(creneauParDefaut());
  protected readonly pmr = signal(false);
  protected readonly disponibles = signal(false);
  protected readonly vue = signal<Vue>('plan');
  protected readonly zoneOuverte = signal<string | null>(null);
  protected readonly miseAJour = signal<Date | null>(null);

  protected readonly peutReserver = computed(() => this.auth.role() === 'MEMBRE');
  private readonly siteId = computed(() => this.auth.utilisateur()?.siteId ?? '');

  /** Actions de l'utilisateur dont il faut annoncer le résultat une fois chargé. */
  private annoncerResultat = false;
  private focaliserDetail = false;

  protected readonly zones = rxResource({
    params: () => ({ site: this.siteId(), creneau: this.creneau(), pmr: this.pmr() }),
    stream: ({ params }) => this.planService.zones(params.site, params.creneau, params.pmr),
  });

  protected readonly detail = rxResource({
    params: () => {
      const zoneId = this.zoneOuverte();
      return zoneId ? { site: this.siteId(), zoneId, creneau: this.creneau(), pmr: this.pmr() } : undefined;
    },
    stream: ({ params }) => this.planService.zone(params.site, params.zoneId, params.creneau, params.pmr),
  });

  protected readonly liste = rxResource({
    params: () =>
      this.vue() === 'liste'
        ? { site: this.siteId(), creneau: this.creneau(), pmr: this.pmr(), disponibles: this.disponibles() }
        : undefined,
    stream: ({ params }) => this.planService.espaces(params.site, params.creneau, params.pmr, params.disponibles),
  });

  protected readonly erreur = computed(() => {
    const e = this.zones.error() ?? this.detail.error() ?? this.liste.error();
    return e ? versProbleme(e).detail : null;
  });

  protected readonly totalLibres = computed(() => {
    const zones = this.zones.value() ?? [];
    return {
      libres: zones.reduce((s, z) => s + z.postesLibres, 0),
      total: zones.reduce((s, z) => s + z.postesReservables, 0),
    };
  });

  constructor() {
    // Résultat d'un changement de créneau ou de filtre, annoncé sans déplacer le focus
    effect(() => {
      if (this.zones.hasValue() && !this.zones.isLoading()) {
        this.miseAJour.set(new Date());
        if (this.annoncerResultat) {
          this.annoncerResultat = false;
          const { libres, total } = this.totalLibres();
          this.annonceur.annoncer(`Plan mis à jour : ${libres} postes libres sur ${total}.`);
        }
      }
    });

    // À l'ouverture d'une salle, le focus va sur son titre une fois les postes chargés
    effect(() => {
      if (this.detail.hasValue() && !this.detail.isLoading() && this.focaliserDetail) {
        this.focaliserDetail = false;
        setTimeout(() => this.detailSalle()?.focaliserTitre());
      }
    });

    // Temps réel : on recharge si le changement concerne le créneau affiché
    inject(TempsReelService)
      .occupation(this.siteId())
      .pipe(
        filter((m) => m.debut === null || m.fin === null || chevauche(this.creneau(), m.debut, m.fin)),
        takeUntilDestroyed(),
      )
      .subscribe((message) => this.changementEnDirect(message));
  }

  protected changerCreneau(creneau: Creneau): void {
    this.annoncerResultat = true;
    this.creneau.set(creneau);
  }

  protected changerPmr(pmr: boolean): void {
    this.annoncerResultat = true;
    this.pmr.set(pmr);
  }

  protected ouvrirSalle(zoneId: string): void {
    this.focaliserDetail = true;
    this.zoneOuverte.set(zoneId);
  }

  protected fermerSalle(): void {
    const zoneId = this.zoneOuverte();
    this.zoneOuverte.set(null);
    if (zoneId) {
      setTimeout(() => this.planSalles()?.focaliser(zoneId));
    }
  }

  private changementEnDirect(message: MessageOccupation): void {
    this.zones.reload();
    this.detail.reload();
    this.liste.reload();

    let texte = `Poste ${message.espaceCode} ${LIBELLES_MESSAGE[message.type]}`;
    if (message.debut && message.fin) {
      texte += ` de ${heureLisible(heureLocale(message.debut))} à ${heureLisible(heureLocale(message.fin))}`;
    }
    this.annonceur.signalerChangement(`${texte}.`);
  }
}
