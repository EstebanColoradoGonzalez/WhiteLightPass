import { TestBed } from '@angular/core/testing';

import { InMemoryDeviceStorage } from '../../../../testing/in-memory-device-storage';
import { startAccess } from '../../../../testing/test-device';
import { PASSPHRASE_A } from '../../../../testing/test-vault';
import { INITIAL_DEVICE_DATA } from '../../../vault/storage/model/device-data';
import { Device } from './device';

describe('Device', () => {
  let storage: InMemoryDeviceStorage;

  beforeEach(() => (storage = new InMemoryDeviceStorage()));

  // US-001 QA-01
  it('given a new device, when asking the status, then it has no vault and nothing pending', async () => {
    // Given
    await startAccess(storage);

    // When
    const status = await TestBed.inject(Device).getStatus();

    // Then
    expect(status).toEqual({
      accessState: 'NO_VAULT',
      connectionState: 'DISCONNECTED',
      requiresKeyFile: null,
      hasUnlockChanged: false,
      pendingChangeCount: 0,
      hasClipboardToClear: false,
    });
  });

  // US-001 QA-05
  it('given a vault, when it opens and locks, then the status follows it', async () => {
    // Given
    const access = await startAccess(storage);
    const device = TestBed.inject(Device);

    // When
    await access.create(PASSPHRASE_A, { acceptsNoRecovery: true, acceptsBrowserRisk: true });
    const open = await device.getStatus();
    await access.lock();
    const locked = await device.getStatus();

    // Then
    expect(open.accessState).toBe('OPEN');
    expect(locked.accessState).toBe('LOCKED');
    expect(locked.requiresKeyFile).toBe(false);
  });

  it('given saved device data, when asking the status, then it tells them', async () => {
    // Given
    storage.vaultCopy = new Uint8Array([1]);
    storage.deviceData = {
      ...INITIAL_DEVICE_DATA,
      accessState: 'TAMPERED_COPY',
      connectionState: 'AWAITING_PROTECTION',
      unadoptedProtectionNumber: 2,
      hasClipboardToClear: true,
      pendingChangeIds: [crypto.randomUUID(), crypto.randomUUID()],
    };
    await startAccess(storage);

    // When
    const status = await TestBed.inject(Device).getStatus();

    // Then
    expect(status).toEqual({
      accessState: 'TAMPERED_COPY',
      connectionState: 'AWAITING_PROTECTION',
      requiresKeyFile: null,
      hasUnlockChanged: true,
      pendingChangeCount: 2,
      hasClipboardToClear: true,
    });
  });
});
