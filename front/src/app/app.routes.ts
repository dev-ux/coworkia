import { Routes } from '@angular/router';

import { connecteGarde, nonConnecteGarde, roleGarde } from './core/auth/gardes';

/**
 * Chaque page a un titre (affiché dans l'onglet et lu en premier par les lecteurs d'écran).
 * Les écrans métier sont chargés à la demande (lazy loading).
 */
export const routes: Routes = [
  { path: '', pathMatch: 'full', redirectTo: 'plan' },
  {
    path: 'connexion',
    title: 'Connexion',
    canActivate: [nonConnecteGarde],
    loadComponent: () => import('./features/connexion/connexion').then((m) => m.Connexion),
  },
  {
    path: 'plan',
    title: 'Plan du site',
    canActivate: [connecteGarde],
    loadComponent: () => import('./features/plan/plan').then((m) => m.Plan),
  },
  {
    path: 'reservations',
    title: 'Mes réservations',
    canActivate: [connecteGarde, roleGarde('MEMBRE')],
    loadComponent: () => import('./features/reservations/mes-reservations/mes-reservations').then((m) => m.MesReservations),
  },
  {
    path: 'reservations/nouvelle',
    title: 'Réserver un poste',
    canActivate: [connecteGarde, roleGarde('MEMBRE')],
    loadComponent: () => import('./features/reservations/reserver/reserver').then((m) => m.Reserver),
  },
  {
    path: 'occupation',
    title: "Tableau de bord d'occupation",
    canActivate: [connecteGarde, roleGarde('GESTIONNAIRE', 'ADMIN')],
    loadComponent: () => import('./features/occupation/tableau-bord/tableau-bord').then((m) => m.TableauBord),
  },
  { path: '**', redirectTo: 'plan' },
];
