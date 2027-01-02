import {
  ApplicationConfig,
  inject,
  provideAppInitializer,
  provideBrowserGlobalErrorListeners,
} from '@angular/core';
import {
  PreloadAllModules,
  provideRouter,
  withDisabledInitialNavigation,
  withPreloading,
} from '@angular/router';

import { routes } from './app.routes';
import { Startup } from './core/startup';
import { DeviceStorage } from './features/vault/storage/service/device-storage';
import { IndexedDbDeviceStorage } from './features/vault/storage/service/indexed-db-device-storage';

/** Connects the components. The only place that knows them all. */
export const appConfig: ApplicationConfig = {
  providers: [
    provideBrowserGlobalErrorListeners(),
    provideRouter(
      routes,
      withDisabledInitialNavigation(),
      // The screens must be there even if the connection is lost after loading the page (CA-05).
      withPreloading(PreloadAllModules),
    ),
    { provide: DeviceStorage, useExisting: IndexedDbDeviceStorage },
    provideAppInitializer(() => inject(Startup).run()),
  ],
};
