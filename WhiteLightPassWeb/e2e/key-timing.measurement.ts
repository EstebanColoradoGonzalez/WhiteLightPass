import { expect, test } from '@playwright/test';
import sodium from 'libsodium-wrappers-sumo';

import { readVaultCopy, writeVaultCopy } from './stored-files';
import { PASSPHRASE_A, PASSPHRASE_B, VaultPage } from './vault-page';

// It measures this computer, so it only runs when WLP_MANUAL_CHECKS is 1, alone:
// npx playwright test --project=Medida

const CHECKS = 10;
const MIN_SECONDS = 0.5;
const MAX_SECONDS_WITH_MOST_PASSES = 60;
const MOST_PASSES = 512;
const KEY_PASSES_POSITION = 71;
const HASH_SIZE = 32;

// US-001 QA-11
test('US-001 QA-11 given a vault of this browser, when checking passphrases, then each takes long enough', async ({
  page,
}) => {
  test.setTimeout(240_000);
  // Given
  const vault = new VaultPage(page);
  await vault.open();
  await vault.create();
  await page.reload();
  await expect(vault.unlocking).toBeVisible();
  const copy = await readVaultCopy(page);

  // When
  const times: number[] = [];
  for (let check = 0; check < CHECKS; check++) times.push(await timeCheck(vault, PASSPHRASE_B));
  for (let check = 0; check < CHECKS; check++) {
    times.push(await timeCheck(vault, PASSPHRASE_A));
    await expect(vault.emptyList).toBeVisible();
    await page.reload();
  }
  await writeVaultCopy(page, await withMostPasses(copy));
  const longest = await timeCheck(vault, PASSPHRASE_A);

  // Then
  process.stdout.write(
    `Pasadas: ${copy.readUInt32BE(KEY_PASSES_POSITION)}\n` +
      `Las ${times.length} comprobaciones: entre ${Math.min(...times).toFixed(3)} y ${Math.max(...times).toFixed(3)} s\n` +
      `Con ${MOST_PASSES} pasadas: ${longest.toFixed(1)} s\n`,
  );
  expect(times).toHaveLength(2 * CHECKS);
  expect(Math.min(...times)).toBeGreaterThanOrEqual(MIN_SECONDS);
  expect(longest).toBeLessThanOrEqual(MAX_SECONDS_WITH_MOST_PASSES);
});

/** Seconds that the page says that it is checking, noted from inside because it is still meanwhile. */
async function timeCheck(vault: VaultPage, passphrase: string): Promise<number> {
  await vault.askToUnlock(passphrase);
  const measured = vault.page.evaluate(
    () =>
      new Promise<number>((resolve) => {
        let start = 0;
        new MutationObserver((_, observer) => {
          const isChecking = document.body.innerText.includes('Comprobando la frase maestra…');
          if (isChecking && !start) start = performance.now();
          if (isChecking || !start) return;
          observer.disconnect();
          resolve((performance.now() - start) / 1000);
        }).observe(document.body, { subtree: true, childList: true, characterData: true });
      }),
  );
  await vault.button('Aceptar').click({ noWaitAfter: true });
  return measured;
}

/** As whoever alters it on purpose would leave it: the copy is whole, and the passphrase looks incorrect. */
async function withMostPasses(copy: Buffer): Promise<Buffer> {
  await sodium.ready;
  const altered = Buffer.from(copy);
  altered.writeUInt32BE(MOST_PASSES, KEY_PASSES_POSITION);
  const end = altered.length - HASH_SIZE;
  altered.set(sodium.crypto_generichash(HASH_SIZE, altered.subarray(0, end), null), end);
  return altered;
}
