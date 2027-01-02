import { Routes } from '@angular/router';

export const credentialsRoutes: Routes = [
  {
    path: 'credentials',
    loadComponent: () =>
      import('./components/credential-list/credential-list').then((file) => file.CredentialList),
  },
];
