import { Routes } from '@angular/router';

import { connecteGarde, nonConnecteGarde } from './core/auth/gardes';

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
  { path: '**', redirectTo: 'plan' },
];
