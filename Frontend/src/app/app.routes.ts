import { Routes } from '@angular/router';
import { Shell } from './layout/shell/shell';

export const routes: Routes = [
  {
    path: '',
    component: Shell,
    children: [
      { path: '', pathMatch: 'full', redirectTo: 'dashboard' },
      {
        path: 'dashboard',
        title: 'Tableau de bord · FINPULSE',
        loadComponent: () => import('./features/dashboard/dashboard').then((m) => m.Dashboard),
      },
      {
        path: 'entreprise',
        title: 'Entreprise & tiers · FINPULSE',
        loadComponent: () => import('./features/entreprise/entreprise').then((m) => m.Entreprise),
      },
      {
        path: 'facturation',
        title: 'Facturation · FINPULSE',
        loadComponent: () => import('./features/facturation/facturation').then((m) => m.Facturation),
      },
      {
        path: 'tresorerie',
        title: 'Trésorerie · FINPULSE',
        loadComponent: () => import('./features/tresorerie/tresorerie').then((m) => m.Tresorerie),
      },
      {
        path: 'risques',
        title: 'Risques · FINPULSE',
        loadComponent: () => import('./features/risques/risques').then((m) => m.Risques),
      },
      {
        path: 'notifications',
        title: 'Notifications · FINPULSE',
        loadComponent: () =>
          import('./features/notifications/notifications').then((m) => m.Notifications),
      },
    ],
  },
  { path: '**', redirectTo: 'dashboard' },
];
