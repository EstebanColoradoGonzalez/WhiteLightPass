import { Routes } from '@angular/router';

export const accessRoutes: Routes = [
  {
    path: 'welcome',
    loadComponent: () => import('./components/welcome/welcome').then((file) => file.Welcome),
  },
  {
    path: 'create',
    loadComponent: () =>
      import('./components/create-vault/create-vault').then((file) => file.CreateVault),
  },
  {
    path: 'unlock',
    loadComponent: () =>
      import('./components/unlock-vault/unlock-vault').then((file) => file.UnlockVault),
  },
];
