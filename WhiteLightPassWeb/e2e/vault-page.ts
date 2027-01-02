import { Locator, Page, expect } from '@playwright/test';

/** Frase A of the test cases. */
export const PASSPHRASE_A = 'Canción verde bajo la lluvia 27';
/** Frase B of the test cases. */
export const PASSPHRASE_B = 'Siete faros miran al norte';

export const NO_RECOVERY =
  'Sin la frase maestra, nadie podrá recuperar la bóveda. No hay pistas ni otra forma de abrirla.';
export const BROWSER_RISK =
  'En un navegador web no se puede garantizar que el equipo no guarde secretos descifrados.';
export const TAMPERED =
  'La copia de la bóveda está alterada o dañada. No se puede abrir y no se ha modificado.';

export const ALREADY_OPEN =
  'WhiteLightPass ya está abierto en otra pestaña. Usa esa pestaña, o ciérrala y recarga esta.';

/** Uses the page as a person does. */
export class VaultPage {
  readonly passphrase: Locator;
  readonly repetition: Locator;
  readonly dialog: Locator;
  readonly emptyList: Locator;
  readonly unlocking: Locator;
  readonly welcome: Locator;

  constructor(readonly page: Page) {
    this.passphrase = page.getByLabel('Frase maestra', { exact: true });
    this.repetition = page.getByLabel('Repetir la frase maestra', { exact: true });
    this.dialog = page.getByRole('dialog');
    this.emptyList = page.getByText('Todavía no hay credenciales.', { exact: true });
    this.unlocking = page.getByRole('heading', { name: 'Abrir la bóveda', exact: true });
    this.welcome = this.button('Crear bóveda');
  }

  button(name: string): Locator {
    return this.page.getByRole('button', { name, exact: true });
  }

  async open(address = '/'): Promise<void> {
    await this.page.goto(address);
  }

  /** From the welcome to the warnings. */
  async askToCreate(passphrase: string): Promise<void> {
    await this.welcome.click();
    await this.passphrase.fill(passphrase);
    await this.repetition.fill(passphrase);
    await this.button('Crear').click();
    await expect(this.dialog).toBeVisible();
  }

  async create(passphrase = PASSPHRASE_A): Promise<void> {
    await this.askToCreate(passphrase);
    await this.button('Aceptar').click();
    await expect(this.emptyList).toBeVisible();
  }

  async askToUnlock(passphrase: string): Promise<void> {
    await this.passphrase.fill(passphrase);
    await this.button('Abrir').click();
    await expect(this.dialog).toBeVisible();
  }

  async unlock(passphrase = PASSPHRASE_A): Promise<void> {
    await this.askToUnlock(passphrase);
    await this.button('Aceptar').click();
  }

  /** CA-04: the unlocking, without any content of the vault and without offering another one. */
  async expectLocked(): Promise<void> {
    await expect(this.unlocking).toBeVisible();
    await expect(this.welcome).toBeHidden();
    await expect(this.emptyList).toBeHidden();
    await expect(this.page.getByText('Credenciales', { exact: true })).toBeHidden();
  }
}
