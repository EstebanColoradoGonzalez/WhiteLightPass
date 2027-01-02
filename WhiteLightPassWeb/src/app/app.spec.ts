import { TestBed } from '@angular/core/testing';
import { Router } from '@angular/router';

import { App } from './app';
import { SingleTab } from './core/single-tab/single-tab';
import { Startup } from './core/startup';
import { Access } from './features/access/shared/service/access';
import { eventually } from './testing/eventually';
import { InMemoryDeviceStorage } from './testing/in-memory-device-storage';
import { Screen } from './testing/screen';
import { startAccess } from './testing/test-device';
import { PASSPHRASE_A, testCopy } from './testing/test-vault';

const ACCEPTED = { acceptsNoRecovery: true, acceptsBrowserRisk: true };
const ADDRESSES = ['/welcome', '/create', '/unlock', '/credentials', '/', '/other'];

describe('App', () => {
  let storage: InMemoryDeviceStorage;
  let access: Access;

  beforeEach(async () => {
    storage = new InMemoryDeviceStorage();
    access = await startAccess(storage);
  });

  // US-001 QA-01
  it('given a device without a vault, when starting, then the welcome leads to the creation and back', async () => {
    // Given
    const screen = await open();
    await screen.waitFor('Crear bóveda');
    const welcome = screen.texts;

    // When
    await screen.press('Crear bóveda');
    await screen.waitFor('Crear la bóveda');
    await screen.press('Volver');
    await screen.waitFor('Crear bóveda');

    // Then
    expect(welcome).toEqual([
      'WhiteLightPass',
      'Guarda tus credenciales en una bóveda cifrada que solo tú puedes leer.',
      'Crear bóveda',
    ]);
  });

  // US-001 QA-05
  it('given an open vault, when it locks, then the list is no longer shown', async () => {
    // Given
    const screen = await open();
    await access.create(PASSPHRASE_A, ACCEPTED);
    await screen.waitFor('Todavía no hay credenciales.');
    const list = screen.texts;

    // When
    await access.lock();
    await screen.waitFor('Abrir la bóveda');

    // Then
    expect(list).toEqual(['Credenciales', 'Todavía no hay credenciales.']);
    expect(screen.texts).not.toContain('Credenciales');
  });

  // US-001 QA-05
  it.each([
    ['without a vault', '/welcome', ['/welcome', '/create']],
    ['with a locked vault', '/unlock', ['/unlock']],
    ['with an open vault', '/credentials', ['/credentials']],
  ])(
    'given a device %s, when writing any address, then only its screens are reached',
    async (state, first, allowed) => {
      // Given
      if (state !== 'without a vault') storage.vaultCopy = testCopy();
      access = await startAccess(storage);
      await open();
      if (state === 'with an open vault') await access.unlock(PASSPHRASE_A, true);
      const router = TestBed.inject(Router);
      await eventually(() => router.url).toBe(first);

      for (const address of ADDRESSES) {
        // When
        await router.navigateByUrl(address);

        // Then
        expect(router.url).toBe(allowed.includes(address) ? address : first);
      }
    },
  );

  // US-001 QA-13
  it('given another tab, when starting, then it only says so and does not read the vault', async () => {
    // Given
    const reading = vi.spyOn(storage, 'hasVaultCopy');

    // When
    const screen = await open(false);

    // Then
    expect(screen.root.textContent?.trim()).toBe(
      'WhiteLightPass ya está abierto en otra pestaña. Usa esa pestaña, o ciérrala y recarga esta.',
    );
    expect(reading).not.toHaveBeenCalled();
  });

  async function open(isOnlyTab = true): Promise<Screen> {
    vi.spyOn(TestBed.inject(SingleTab), 'acquire').mockResolvedValue(isOnlyTab);
    await TestBed.inject(Startup).run();
    return Screen.show(App);
  }
});
