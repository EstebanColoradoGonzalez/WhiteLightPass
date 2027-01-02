import { Routes } from '@angular/router';

import { screenGuard } from './core/navigation/screen-guard';

export const routes: Routes = [
  // The guard leads from the welcome to the screen that corresponds.
  { path: '', pathMatch: 'full', redirectTo: '/welcome' },
  {
    path: '',
    canActivateChild: [screenGuard],
    children: [
      {
        path: '',
        loadChildren: () =>
          import('./features/access/access.routes').then((file) => file.accessRoutes),
      },
      {
        path: '',
        loadChildren: () =>
          import('./features/credentials/credentials.routes').then(
            (file) => file.credentialsRoutes,
          ),
      },
    ],
  },
  { path: '**', redirectTo: '/welcome' },
];
