import { readFileSync } from 'node:fs';

import { expect, test } from '@playwright/test';

import { readVaultCopy, writeVaultCopy } from './stored-files';
import { PASSPHRASE_A, PASSPHRASE_B, VaultPage } from './vault-page';

test.describe('shared copies', () => {
  for (const origin of ['windows', 'android']) {
    // US-001 QA-20
    test(`US-001 QA-20 given the copy created by ${origin}, when unlocking it, then only its passphrase opens it`, async ({
      page,
    }) => {
      // Given
      const copy = readFileSync(`../shared-test-cases/vault-file/created-by-${origin}/vault.wlp`);
      const vault = new VaultPage(page);
      await vault.open();
      await vault.create();
      await page.reload();
      await expect(vault.unlocking).toBeVisible();
      await writeVaultCopy(page, copy);
      await page.reload();

      // When, Then
      await vault.unlock(PASSPHRASE_B);
      await expect(page.getByRole('alert')).toHaveText(
        'La frase maestra no es correcta. Vuelve a intentarlo.',
      );
      await vault.expectLocked();

      // When, Then
      await vault.unlock(PASSPHRASE_A);
      await expect(vault.emptyList).toBeVisible();
      expect((await readVaultCopy(page)).equals(copy)).toBe(true);
    });
  }
});
