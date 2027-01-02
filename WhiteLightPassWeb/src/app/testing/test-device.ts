import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';

import { routes } from '../app.routes';
import { Access } from '../features/access/shared/service/access';
import { Clock } from '../features/access/shared/service/clock';
import { DeviceStorage } from '../features/vault/storage/service/device-storage';
import { Libsodium } from '../features/vault/vault-file/service/libsodium';
import { FakeClock } from './fake-clock';
import { InMemoryDeviceStorage } from './in-memory-device-storage';

/** Starts the application as a new page does, over what the storage already has. */
export async function startAccess(storage: InMemoryDeviceStorage): Promise<Access> {
  TestBed.resetTestingModule();
  TestBed.configureTestingModule({
    providers: [
      provideRouter(routes),
      { provide: DeviceStorage, useValue: storage },
      { provide: Clock, useValue: new FakeClock() },
    ],
  });
  await TestBed.inject(Libsodium).ready;
  const access = TestBed.inject(Access);
  await access.start();
  return access;
}
