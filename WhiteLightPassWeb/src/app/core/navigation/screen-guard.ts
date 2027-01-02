import { inject } from '@angular/core';
import { CanActivateChildFn, Router } from '@angular/router';

import { Device } from '../../features/device/shared/service/device';
import { firstAddressOf, isAllowed } from './screens';

/** Without an open vault, no address leads to its content (CA-04). */
export const screenGuard: CanActivateChildFn = (_route, { url }) => {
  const state = inject(Device).accessState();
  return isAllowed(url, state) || inject(Router).parseUrl(firstAddressOf(state));
};
