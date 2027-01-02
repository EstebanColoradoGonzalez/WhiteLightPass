import { expect, test } from '@playwright/test';

import { SAVE_MOMENTS, stopAt } from './save-moments';
import { PASSPHRASE_A, VaultPage } from './vault-page';

const NOT_SAVED =
  'La bóveda no se guardó en este dispositivo. Puede que falte espacio: libéralo y vuelve a intentarlo.';
// The device data fit in it, and the copy does not. Only Chromium lets a test reduce it.
const SMALL_QUOTA_BYTES = 200_000;

test.describe('storage', () => {
  // US-001 QA-12
  test('US-001 QA-12 given a browser without space, when creating, then it says so and can be retried', async ({
    page,
    context,
    baseURL,
  }) => {
    // Given
    const vault = new VaultPage(page);
    await vault.open();
    const browser = await context.newCDPSession(page);
    const origin = String(baseURL);
    await browser.send('Storage.overrideQuotaForOrigin', { origin, quotaSize: SMALL_QUOTA_BYTES });

    // When
    await vault.askToCreate(PASSPHRASE_A);
    await vault.button('Aceptar').click();

    // Then
    await expect(page.getByText(NOT_SAVED, { exact: true })).toBeVisible();
    await expect(page.getByRole('heading', { name: 'Crear la bóveda', exact: true })).toBeVisible();

    // When, Then: start again.
    await vault.open();
    await expect(vault.welcome).toBeVisible();

    // When, Then: with space.
    await browser.send('Storage.overrideQuotaForOrigin', { origin });
    await vault.create();
  });

  for (const moment of SAVE_MOMENTS) {
    // US-001 QA-19
    test(`US-001 QA-19 given a save, when closing the page ${moment.moment}, then there is a whole vault or none`, async ({
      page,
      context,
    }) => {
      // Given
      const reached = await stopAt(page, moment);
      const first = new VaultPage(page);
      await first.open();
      await first.askToCreate(PASSPHRASE_A);

      // When
      await first.button('Aceptar').click();
      await reached();
      await page.close();

      // Then
      const second = new VaultPage(await context.newPage());
      await second.open();
      await expect(second.unlocking.or(second.welcome)).toBeVisible();
      const hasVault = await second.unlocking.isVisible();
      if (moment.leaves !== 'either') expect(hasVault).toBe(moment.leaves === 'a vault');
      if (!hasVault) return;
      await second.unlock();
      await expect(second.emptyList).toBeVisible();
    });
  }
});
