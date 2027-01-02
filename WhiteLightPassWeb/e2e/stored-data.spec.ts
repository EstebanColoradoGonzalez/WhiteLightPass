import { expect, test } from '@playwright/test';

import { findWord, readEverythingStored, readVaultCopy, writeVaultCopy } from './stored-files';
import { PASSPHRASE_A, PASSPHRASE_B, TAMPERED, VaultPage } from './vault-page';

test.describe('stored data', () => {
  // US-001 QA-16, QA-17
  test('US-001 QA-16 given a vault that was used, when searching what was saved, then nothing can be read', async ({
    page,
    context,
  }) => {
    // Given
    const vault = new VaultPage(page);
    await vault.open();
    await vault.create();
    await page.reload();
    await vault.unlock(PASSPHRASE_B);
    await expect(page.getByRole('alert')).toBeVisible();
    await vault.unlock(PASSPHRASE_A);
    await expect(vault.emptyList).toBeVisible();
    await page.reload();

    // When
    const stored = await readEverythingStored(page);
    stored.push({ place: 'context', content: JSON.stringify(await context.cookies()) });

    // Then: if the search did not find what is there, not finding the secrets would prove nothing.
    expect(findWord('WLPVAULT', stored)).toHaveLength(1);
    expect(findWord('accessState', stored)).toHaveLength(1);
    const words = [PASSPHRASE_A, PASSPHRASE_B, 'changes', 'CREATE', 'padding'];
    expect(words.flatMap((word) => findWord(word, stored))).toEqual([]);
    expect((await readVaultCopy(page)).length).toBe(1_048_576);
  });

  // US-001 QA-15
  test('US-001 QA-15 given a copy with a changed byte, when unlocking it, then it is not opened nor touched', async ({
    page,
  }) => {
    // Given
    const vault = new VaultPage(page);
    await vault.open();
    await vault.create();
    await page.reload();
    await expect(vault.unlocking).toBeVisible();
    const altered = await readVaultCopy(page);
    altered[altered.length / 2] ^= 1;
    await writeVaultCopy(page, altered);
    await page.reload();

    // When
    await vault.unlock(PASSPHRASE_A);

    // Then
    const message = page.getByText(TAMPERED, { exact: true });
    await expect(message).toBeVisible();
    await expect(vault.passphrase).toBeHidden();
    await vault.expectLocked();
    await page.reload();
    await expect(message).toBeVisible();
    await expect(vault.passphrase).toBeHidden();
    await expect(vault.button('Abrir')).toBeHidden();
    await vault.expectLocked();
    expect((await readVaultCopy(page)).equals(altered)).toBe(true);
  });
});
