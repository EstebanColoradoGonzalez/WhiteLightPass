import { Injectable, effect, inject, untracked } from '@angular/core';
import { Router } from '@angular/router';

import { Device } from '../../features/device/shared/service/device';
import { firstAddressOf, isAllowed } from './screens';

/** Changes the screen when the access changes (INT-01). */
@Injectable({ providedIn: 'root' })
export class ScreenNavigator {
  private readonly device = inject(Device);
  private readonly router = inject(Router);

  private readonly following = effect(() => {
    const state = this.device.accessState();
    untracked(() => {
      if (!this.router.navigated || isAllowed(this.router.url, state)) return;
      // The previous screen does not stay in the history of the browser.
      void this.router.navigateByUrl(firstAddressOf(state), { replaceUrl: true });
    });
  });

  start(): void {
    this.router.initialNavigation();
  }
}
