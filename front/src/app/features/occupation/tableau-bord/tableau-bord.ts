import { Component, computed, inject, signal } from '@angular/core';
import { rxResource, takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormsModule } from '@angular/forms';
import {
  CategoryScale,
  Chart,
  ChartConfiguration,
  Legend,
  LineController,
  LineElement,
  LinearScale,
  PointElement,
  Tooltip,
} from 'chart.js';
import { BaseChartDirective } from 'ng2-charts';
import { debounceTime, interval, merge } from 'rxjs';

import { Historique, Periode, PointHistorique } from '../../../core/api/modeles';
import { AuthService } from '../../../core/auth/auth.service';
import { versProbleme } from '../../../core/erreurs/probleme';
import { TempsReelService } from '../../../core/temps-reel/temps-reel.service';
import { AnnonceurService } from '../../../shared/annonceur.service';
import { dateIso } from '../../../shared/creneau';
import { OccupationService } from '../occupation.service';

// Seuls les éléments utilisés sont chargés (bundle plus léger que registerables)
Chart.register(LineController, LineElement, PointElement, LinearScale, CategoryScale, Tooltip, Legend);

const PERIODES: { valeur: Periode; libelle: string }[] = [
  { valeur: 'JOUR', libelle: 'La journée, heure par heure' },
  { valeur: 'SEMAINE', libelle: 'Les 7 derniers jours' },
  { valeur: 'MOIS', libelle: 'Les 30 derniers jours' },
];

/** Couleurs à 3:1 au moins sur blanc (WCAG 1.4.11) ; les séries se distinguent aussi par le trait et la forme des points. */
const COULEUR_SITE = '#1f4e79';
const COULEUR_SALLE = '#a15c00';

const pourcentage = new Intl.NumberFormat('fr-FR', { style: 'percent', maximumFractionDigits: 1 });

interface LigneDonnees {
  libelle: string;
  site: number;
  salles: (number | null)[];
}

/**
 * Tableau de bord du gestionnaire : occupation en direct et historique.
 *
 * Accessibilité : le graphique (canvas) a un nom accessible qui résume la tendance,
 * et toutes ses valeurs sont dans un tableau de données (RGAA 1.3 et 5.x, WCAG 1.1.1).
 * Les données en direct sont déjà un tableau, la barre n'en est qu'une illustration.
 */
@Component({
  selector: 'app-tableau-bord',
  imports: [FormsModule, BaseChartDirective],
  templateUrl: './tableau-bord.html',
  styleUrl: './tableau-bord.scss',
})
export class TableauBord {
  private readonly auth = inject(AuthService);
  private readonly occupation = inject(OccupationService);
  private readonly annonceur = inject(AnnonceurService);

  private readonly siteId = computed(() => this.auth.utilisateur()?.siteId ?? '');
  private readonly mouvementReduit = matchMedia('(prefers-reduced-motion: reduce)').matches;

  protected readonly periodes = PERIODES;
  protected readonly aujourdhui = dateIso(new Date());
  protected readonly periode = signal<Periode>('SEMAINE');
  protected readonly au = signal(this.aujourdhui);
  protected readonly salleComparee = signal<string>('');
  protected readonly exportEnCours = signal(false);
  protected readonly erreurExport = signal<string | null>(null);

  protected readonly direct = rxResource({
    params: () => this.siteId() || undefined,
    stream: ({ params }) => this.occupation.direct(params),
  });

  protected readonly historique = rxResource({
    params: () => (this.siteId() ? { site: this.siteId(), periode: this.periode(), au: this.au() } : undefined),
    stream: ({ params }) => this.occupation.historique(params.site, params.periode, params.au),
  });

  protected readonly formatTaux = (taux: number) => pourcentage.format(taux / 100);

  protected readonly heureMiseAJour = computed(() => {
    const valeur = this.direct.value();
    return valeur ? new Date(valeur.horodatage).toLocaleTimeString('fr-FR', { hour: '2-digit', minute: '2-digit' }) : '';
  });

  protected readonly titrePeriode = computed(() => {
    const h = this.historique.value();
    if (!h) {
      return '';
    }
    return h.periode === 'JOUR' ? `le ${this.jourLong(h.au)}` : `du ${this.jourLong(h.du)} au ${this.jourLong(h.au)}`;
  });

  /** Lignes du tableau de données : une par tranche (heure ou jour), une colonne par salle. */
  protected readonly lignes = computed<LigneDonnees[]>(() => {
    const h = this.historique.value();
    if (!h) {
      return [];
    }
    const parSalle = h.salles.map((s) => new Map(s.points.map((p) => [p.debut, p.tauxMoyen])));
    return h.site.map((p) => ({
      libelle: this.libelleTranche(h, p),
      site: p.tauxMoyen,
      salles: parSalle.map((m) => m.get(p.debut) ?? null),
    }));
  });

  /** Résumé lu par les lecteurs d'écran à la place du graphique. */
  protected readonly resumeGraphique = computed(() => {
    const h = this.historique.value();
    if (!h || h.site.length === 0) {
      return '';
    }
    const moyenne = h.site.reduce((total, p) => total + p.tauxMoyen, 0) / h.site.length;
    const max = h.site.reduce((a, b) => (b.tauxMoyen > a.tauxMoyen ? b : a));
    const salle = h.salles.find((s) => s.code === this.salleComparee());
    return (
      `Graphique de l'occupation du site ${this.titrePeriode()}` +
      (salle ? `, comparée à la salle ${salle.nom}` : '') +
      `. Moyenne ${this.formatTaux(moyenne)}, pic à ${this.formatTaux(max.tauxMoyen)} (${this.libelleTranche(h, max)}).` +
      ' Le détail est dans le tableau de données qui suit.'
    );
  });

  protected readonly donneesGraphique = computed<ChartConfiguration<'line'>['data']>(() => {
    const h = this.historique.value();
    if (!h) {
      return { labels: [], datasets: [] };
    }
    const datasets: ChartConfiguration<'line'>['data']['datasets'] = [
      {
        label: 'Site entier',
        data: h.site.map((p) => p.tauxMoyen),
        borderColor: COULEUR_SITE,
        backgroundColor: COULEUR_SITE,
        borderWidth: 3,
        pointStyle: 'circle',
        pointRadius: 4,
      },
    ];
    const salle = h.salles.find((s) => s.code === this.salleComparee());
    if (salle) {
      const valeurs = new Map(salle.points.map((p) => [p.debut, p.tauxMoyen]));
      datasets.push({
        label: `Salle ${salle.nom}`,
        data: h.site.map((p) => valeurs.get(p.debut) ?? null),
        borderColor: COULEUR_SALLE,
        backgroundColor: COULEUR_SALLE,
        borderWidth: 3,
        borderDash: [8, 5],
        pointStyle: 'triangle',
        pointRadius: 6,
      });
    }
    return { labels: h.site.map((p) => this.libelleTranche(h, p, true)), datasets };
  });

  protected readonly optionsGraphique: ChartConfiguration<'line'>['options'] = {
    responsive: true,
    maintainAspectRatio: false,
    animation: this.mouvementReduit ? false : { duration: 400 },
    interaction: { mode: 'index', intersect: false },
    scales: {
      y: {
        min: 0,
        max: 100,
        ticks: { callback: (v) => `${v} %`, color: '#44474e' },
        title: { display: true, text: "Taux d'occupation", color: '#44474e' },
      },
      x: { ticks: { color: '#44474e', maxRotation: 0, autoSkip: true } },
    },
    plugins: {
      legend: { labels: { usePointStyle: true, color: '#1b1b1f' } },
      tooltip: { callbacks: { label: (c) => `${c.dataset.label} : ${this.formatTaux(Number(c.parsed.y))}` } },
    },
  };

  constructor() {
    // Direct : rechargé à chaque réservation ou annulation diffusée, et chaque minute
    // (une réservation qui commence ne génère pas de message, mais change l'occupation).
    const site = this.siteId();
    if (site) {
      merge(inject(TempsReelService).occupation(site), interval(60_000))
        .pipe(debounceTime(1000), takeUntilDestroyed())
        .subscribe(() => this.direct.reload());
    }
  }

  protected exporter(): void {
    const site = this.siteId();
    if (!site || this.exportEnCours()) {
      return;
    }
    this.erreurExport.set(null);
    this.exportEnCours.set(true);
    const nom = `occupation-${this.periode().toLowerCase()}-${this.au()}.csv`;
    this.occupation.exportCsv(site, this.periode(), this.au()).subscribe({
      next: (fichier) => {
        this.exportEnCours.set(false);
        const url = URL.createObjectURL(fichier);
        const lien = document.createElement('a');
        lien.href = url;
        lien.download = nom;
        lien.click();
        setTimeout(() => URL.revokeObjectURL(url), 1000);
        this.annonceur.annoncer(`Fichier ${nom} téléchargé.`);
      },
      error: (erreur: unknown) => {
        this.exportEnCours.set(false);
        this.erreurExport.set(`L'export a échoué : ${versProbleme(erreur).detail}`);
      },
    });
  }

  protected changerDate(date: string): void {
    if (date && date <= this.aujourdhui) {
      this.au.set(date);
    }
  }

  private jourLong(date: string): string {
    return new Date(`${date}T12:00:00`).toLocaleDateString('fr-FR', { weekday: 'long', day: 'numeric', month: 'long' });
  }

  /** « 14 h » pour la journée, « lundi 14 décembre » (ou « lun. 14/12 » sur l'axe) pour les jours. */
  private libelleTranche(h: Historique, p: PointHistorique, court = false): string {
    const d = new Date(p.debut);
    if (h.granularite === 'HEURE') {
      return `${d.getHours()} h`;
    }
    return court
      ? d.toLocaleDateString('fr-FR', { weekday: 'short', day: '2-digit', month: '2-digit' })
      : d.toLocaleDateString('fr-FR', { weekday: 'long', day: 'numeric', month: 'long' });
  }
}
