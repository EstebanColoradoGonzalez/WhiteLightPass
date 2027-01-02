import { expect, test } from '@playwright/test';

import { BROWSER_RISK, NO_RECOVERY, PASSPHRASE_A, VaultPage } from './vault-page';

test.describe('create and unlock', () => {
  // US-001 QA-01
  test('US-001 QA-01 given a new browser, when creating the vault, then the empty list is shown', async ({
    page,
    request,
  }) => {
    // Given
    const vault = new VaultPage(page);
    await vault.open();
    await expect(page).toHaveTitle('WhiteLightPass');
    await expect(page.locator('html')).toHaveAttribute('lang', 'es');
    await expect(page.getByRole('heading', { name: 'WhiteLightPass', exact: true })).toBeVisible();
    await expect(
      page.getByText('Guarda tus credenciales en una bóveda cifrada que solo tú puedes leer.', {
        exact: true,
      }),
    ).toBeVisible();
    await expect(page.locator('img')).toHaveJSProperty('naturalWidth', 256);
    const icon = await request.get('/favicon.ico');
    // The server answers with the page for a file that does not exist.
    expect((await icon.body()).subarray(0, 4)).toEqual(Buffer.from([0, 0, 1, 0]));

    // When
    await vault.welcome.click();
    await expect(page.getByRole('heading', { name: 'Crear la bóveda', exact: true })).toBeVisible();
    await expect(vault.button('Volver')).toBeVisible();
    await expect(vault.passphrase).toHaveAttribute('type', 'password');
    await vault.passphrase.fill(PASSPHRASE_A);
    await vault.button('Ver la frase maestra').click();
    await expect(vault.passphrase).toHaveAttribute('type', 'text');
    await vault.button('Ocultar la frase maestra').click();
    await vault.repetition.fill(PASSPHRASE_A);
    await vault.button('Ver la repetición').click();
    await vault.button('Ocultar la repetición').click();
    await vault.button('Crear').click();
    await expect(
      vault.dialog.getByRole('heading', { name: 'Antes de crear la bóveda', exact: true }),
    ).toBeVisible();
    await expect(vault.dialog.getByRole('paragraph')).toHaveText([NO_RECOVERY, BROWSER_RISK]);
    await vault.button('Aceptar').click();

    // Then
    await expect(vault.emptyList).toBeVisible();
    await expect(page.getByRole('heading', { name: 'Credenciales', exact: true })).toBeVisible();
  });

  // US-001 QA-05
  test('US-001 QA-05 given an open vault, when closing or reloading the page, then it is locked', async ({
    page,
    context,
  }) => {
    // Given
    const first = new VaultPage(page);
    await first.open();
    await first.create();
    await page.goBack().catch(() => undefined);
    await page.goto('/credentials');

    // When, Then: written address, which loads the page again.
    await first.expectLocked();
    await expect(page).toHaveURL(/\/unlock$/);

    // When, Then: reload.
    await first.unlock();
    await expect(first.emptyList).toBeVisible();
    await page.reload();
    await first.expectLocked();

    // When, Then: another page and the back button, which may bring it as it was.
    await first.unlock();
    await expect(first.emptyList).toBeVisible();
    await page.goto('about:blank');
    await page.goBack();
    await first.expectLocked();

    // When, Then: close.
    await first.unlock();
    await expect(first.emptyList).toBeVisible();
    await page.close();
    const second = new VaultPage(await context.newPage());
    await second.open();
    await second.expectLocked();
    for (const address of ['/credentials', '/create', '/welcome']) {
      await second.open(address);
      await second.expectLocked();
    }
  });

  // US-001 QA-06
  test('US-001 QA-06 given an open vault, when using another tab, then it stays open', async ({
    page,
    context,
  }) => {
    // Given
    const vault = new VaultPage(page);
    await vault.open();
    await vault.create();

    // When
    const other = await context.newPage();
    await other.goto('about:blank');
    await other.bringToFront();
    await page.bringToFront();

    // Then
    await expect(vault.emptyList).toBeVisible();
    await expect(page).toHaveURL(/\/credentials$/);
  });

  // US-001 QA-07
  test('US-001 QA-07 given no connection, when unlocking, then it says that it works and opens', async ({
    page,
    context,
  }) => {
    // Given
    const vault = new VaultPage(page);
    await vault.open();
    await vault.create();
    await page.reload();
    await expect(vault.unlocking).toBeVisible();
    await page.waitForLoadState('networkidle');
    await context.setOffline(true);
    // The page is still while it calculates, so what it showed is noted from inside.
    await page.evaluate(() => {
      const seen: string[] = [];
      Object.assign(window, { seen });
      new MutationObserver(() => {
        const status = document.querySelector('[role=status]')?.textContent?.trim();
        const button = document.querySelector<HTMLButtonElement>('button[type=submit]');
        if (status) seen.push(`${status} ${button?.disabled}`);
      }).observe(document.body, { subtree: true, childList: true, characterData: true });
    });

    // When
    await vault.askToUnlock(PASSPHRASE_A);
    await vault.button('Aceptar').dblclick({ noWaitAfter: true });

    // Then
    await expect(vault.emptyList).toBeVisible();
    const seen = await page.evaluate(() => (window as unknown as { seen: string[] }).seen);
    expect(new Set(seen)).toEqual(new Set(['Comprobando la frase maestra… true']));
  });

  // US-001 QA-18
  test('US-001 QA-18 given the page, when creating and unlocking, then it only asks for its own files', async ({
    page,
    context,
    baseURL,
  }) => {
    // Given
    const origins: string[] = [];
    context.on('request', (request) => origins.push(new URL(request.url()).origin));
    page.on('websocket', (socket) => origins.push(socket.url()));
    const vault = new VaultPage(page);

    // When
    await vault.open();
    await vault.create();
    await page.reload();
    await vault.unlock();
    await expect(vault.emptyList).toBeVisible();

    // Then
    expect(origins.length).toBeGreaterThan(0);
    expect(new Set(origins)).toEqual(new Set([baseURL]));
  });
});
