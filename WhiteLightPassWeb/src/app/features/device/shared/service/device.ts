import { Injectable, inject } from '@angular/core';

import { Access } from '../../../access/shared/service/access';
import { INITIAL_DEVICE_DATA } from '../../../vault/storage/model/device-data';
import { DeviceStorage } from '../../../vault/storage/service/device-storage';
import { DeviceStatus } from '../model/device-status';

/** Says how the device is (COM-02). */
@Injectable({ providedIn: 'root' })
export class Device {
  private readonly access = inject(Access);
  private readonly storage = inject(DeviceStorage);

  /** The part of the status that chooses the screen, at once. */
  readonly accessState = this.access.state;

  /** INT-01. Only asks; changes nothing. */
  async getStatus(): Promise<DeviceStatus> {
    const data = (await this.storage.readDeviceData()) ?? INITIAL_DEVICE_DATA;
    const accessState = this.accessState();
    return {
      accessState,
      connectionState: data.connectionState,
      requiresKeyFile: accessState === 'LOCKED' || accessState === 'OPEN' ? false : null,
      hasUnlockChanged: data.unadoptedProtectionNumber !== null,
      pendingChangeCount: data.pendingChangeIds.length,
      hasClipboardToClear: data.hasClipboardToClear,
    };
  }
}
