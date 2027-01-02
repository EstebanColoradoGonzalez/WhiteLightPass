import { DOCUMENT, Injectable, inject } from '@angular/core';

import { Access } from '../../features/access/shared/service/access';

/** Closing or reloading the page locks the vault (CA-04). */
@Injectable({ providedIn: 'root' })
export class PageClosing {
  private readonly access = inject(Access);
  private readonly window = inject(DOCUMENT).defaultView;

  start(): void {
    this.window?.addEventListener('pagehide', () => void this.access.lock());
    // The browser may keep a closed page to show it again with the back button. It starts from zero.
    this.window?.addEventListener('pageshow', (event) => {
      if (event.persisted) this.window?.location.reload();
    });
  }
}
