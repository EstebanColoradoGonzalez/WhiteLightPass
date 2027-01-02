import { Injectable, inject } from '@angular/core';

import { Access } from '../features/access/shared/service/access';
import { PageClosing } from './page/page-closing';
import { SingleTab } from './single-tab/single-tab';

/** What happens before the first screen. */
@Injectable({ providedIn: 'root' })
export class Startup {
  private readonly singleTab = inject(SingleTab);
  private readonly access = inject(Access);
  private readonly pageClosing = inject(PageClosing);

  private isOnly = false;

  /** If it is not the only one, this tab only says so. */
  get isOnlyTab(): boolean {
    return this.isOnly;
  }

  async run(): Promise<void> {
    this.isOnly = await this.singleTab.acquire();
    // Another tab has the vault: this one does not even read it.
    if (!this.isOnly) return;
    this.pageClosing.start();
    await this.access.start();
  }
}
