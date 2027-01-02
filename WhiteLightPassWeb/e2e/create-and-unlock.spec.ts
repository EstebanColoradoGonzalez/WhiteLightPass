import { expect, test } from '@playwright/test';

import { BROWSER_RISK, NO_RECOVERY, PASSPHRASE_A, PASSPHRASE_B, VaultPage } from './vault-page';

test.describe('create and unlock', () => {
  // US-001 QA-01
  test('QA-01 given a new browser, when creating the vault, then the empty list is shown', async ({
    page,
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

  // US-001 QA-02
  test('QA-02 given the warnings, when cancelling and coming back, then there is no vault', async ({
    page,
  }) => {
    // Given
    const vault = new VaultPage(page);
    await vault.open();
    await vault.askToCreate(PASSPHRASE_A);

    // When
    await vault.button('Cancelar').click();
    await expect(vault.dialog).toBeHidden();
    await expect(page.getByRole('heading', { name: 'Crear la bóveda', exact: true })).toBeVisible();
    await vault.button('Crear').click();
    await expect(vault.dialog).toBeVisible();
    await page.keyboard.press('Escape');
    await expect(vault.dialog).toBeHidden();
    await vault.open();

    // Then
    await expect(vault.welcome).toBeVisible();
  });

  // US-001 QA-05
  test('QA-05 given an open vault, when closing or reloading the page, then it is locked', async ({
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
  test('QA-06 given an open vault, when using another tab, then it stays open', async ({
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
  test('QA-07 given no connection, when unlocking, then it says that it works and opens', async ({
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

  // US-001 QA-08
  test('QA-08 given another passphrase, when unlocking, then it says so and can be retried', async ({
    page,
  }) => {
    // Given
    const vault = new VaultPage(page);
    await vault.open();
    await vault.create();
    await page.reload();

    // When
    await vault.unlock(PASSPHRASE_B);

    // Then
    await expect(
      page.getByText('La frase maestra no es correcta. Vuelve a intentarlo.', { exact: true }),
    ).toBeVisible();
    await expect(vault.passphrase).toHaveValue('');
    await expect(vault.passphrase).toBeFocused();
    await vault.unlock(PASSPHRASE_A);
    await expect(vault.emptyList).toBeVisible();
  });

  // US-001 QA-10
  test('QA-10 given the browser, when creating and unlocking, then it warns the five times', async ({
    page,
  }) => {
    // Given
    const vault = new VaultPage(page);
    const risk = vault.dialog.getByText(BROWSER_RISK, { exact: true });
    await vault.open();

    // When, Then: create, cancel, repeat and accept.
    await vault.askToCreate(PASSPHRASE_A);
    await expect(risk).toBeVisible();
    await vault.button('Cancelar').click();
    await vault.button('Crear').click();
    await expect(risk).toBeVisible();
    await vault.button('Aceptar').click();
    await expect(vault.emptyList).toBeVisible();

    // When, Then: unlock and cancel.
    await page.reload();
    await vault.askToUnlock(PASSPHRASE_A);
    await expect(risk).toBeVisible();
    await vault.button('Cancelar').click();
    await vault.expectLocked();

    // When, Then: unlock and accept.
    await vault.askToUnlock(PASSPHRASE_A);
    await expect(risk).toBeVisible();
    await vault.button('Aceptar').click();
    await expect(vault.emptyList).toBeVisible();

    // When, Then: once more.
    await page.reload();
    await vault.askToUnlock(PASSPHRASE_A);
    await expect(risk).toBeVisible();
  });

  // US-001 QA-18
  test('QA-18 given the page, when creating and unlocking, then it only asks for its own files', async ({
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
