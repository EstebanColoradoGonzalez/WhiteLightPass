import { eventually } from '../../../../testing/eventually';
import { InMemoryDeviceStorage } from '../../../../testing/in-memory-device-storage';
import { Screen } from '../../../../testing/screen';
import { startAccess } from '../../../../testing/test-device';
import { PASSPHRASE_A, PASSPHRASE_B, testCopy } from '../../../../testing/test-vault';
import { Access } from '../../shared/service/access';
import { UnlockVault } from './unlock-vault';

const PASSPHRASE = 'Frase maestra';
const INCORRECT = 'La frase maestra no es correcta. Vuelve a intentarlo.';
const TAMPERED =
  'La copia de la bóveda está alterada o dañada. No se puede abrir y no se ha modificado.';
const WARNINGS = [
  'Antes de abrir la bóveda',
  'En un navegador web no se puede garantizar que el equipo no guarde secretos descifrados.',
  'Aceptar',
  'Cancelar',
];

describe('UnlockVault', () => {
  let storage: InMemoryDeviceStorage;
  let access: Access;
  let screen: Screen;

  beforeEach(async () => {
    storage = new InMemoryDeviceStorage();
    await startAccess(storage);
    storage.vaultCopy = testCopy();
    await start();
  });

  // US-001 QA-05
  it('given a vault, when the screen appears, then it only asks for the passphrase', () => {
    // Given, When, Then
    expect(screen.texts).toEqual(['Abrir la bóveda', PASSPHRASE, 'Abrir']);
    expect(screen.field(PASSPHRASE).type).toBe('password');
    expect(document.activeElement).toBe(screen.field(PASSPHRASE));
  });

  // US-001 QA-07, QA-10
  it('given the right passphrase, when unlocking, then it says that it works and ignores another press', async () => {
    // Given
    await ask(PASSPHRASE_A);
    const warnings = dialogTexts();
    await screen.press('Aceptar');
    const texts = screen.texts;
    const isDisabled = screen.button('Abrir').disabled;

    // When
    screen.root.querySelector('form')?.dispatchEvent(new Event('submit', { cancelable: true }));
    await eventually(() => access.state()).toBe('OPEN');

    // Then
    expect(warnings).toEqual(WARNINGS);
    expect(texts).toContain('Comprobando la frase maestra…');
    expect(isDisabled).toBe(true);
    expect(dialogTexts()).toEqual([]);
    await eventually(() => screen.field(PASSPHRASE).value).toBe('');
  });

  // US-001 QA-10
  it('given the warning, when cancelling it, then it stays locked and is asked again', async () => {
    // Given
    await ask(PASSPHRASE_A);

    // When
    await screen.press('Cancelar');
    const afterCancelling = dialogTexts();
    await ask(PASSPHRASE_A);

    // Then
    expect(afterCancelling).toEqual([]);
    expect(dialogTexts()).toEqual(WARNINGS);
    expect(access.state()).toBe('LOCKED');
  });

  // US-001 QA-10
  it('given a warning that was accepted, when starting and unlocking again, then it is shown again', async () => {
    // Given
    await ask(PASSPHRASE_A);
    await screen.press('Aceptar');
    await eventually(() => access.state()).toBe('OPEN');

    // When
    await start();
    await ask(PASSPHRASE_A);

    // Then
    expect(dialogTexts()).toEqual(WARNINGS);
    expect(access.state()).toBe('LOCKED');
  });

  // US-001 QA-08
  it.each([
    PASSPHRASE_B,
    'canción verde bajo la lluvia 27',
    'Cancion verde bajo la lluvia 27',
    'Canción verde bajo la lluvia 27 ',
    'Canción verde bajo la lluvia 2',
  ])('given "%s", when unlocking, then it says so and is ready to write', async (passphrase) => {
    // Given, When
    await ask(passphrase);
    await screen.press('Aceptar');
    await screen.waitFor(INCORRECT);

    // Then
    expect(access.state()).toBe('LOCKED');
    expect(screen.field(PASSPHRASE).value).toBe('');
    expect(document.activeElement).toBe(screen.field(PASSPHRASE));
  });

  // US-001 QA-08
  it('given an empty field after an error, when unlocking, then it asks for the passphrase', async () => {
    // Given
    await ask(PASSPHRASE_B);
    await screen.press('Aceptar');
    await screen.waitFor(INCORRECT);

    // When
    await screen.press('Abrir');
    await eventually(() => screen.reasonOf(PASSPHRASE)).toBe('Falta la frase maestra');

    // Then
    expect(screen.texts).not.toContain(INCORRECT);
    expect(dialogTexts()).toEqual([]);
  });

  // US-001 QA-15
  it('given a tampered copy, when unlocking, then it says so and asks for nothing also after a restart', async () => {
    // Given
    if (storage.vaultCopy) storage.vaultCopy[500_000] ^= 1;

    // When
    await ask(PASSPHRASE_A);
    await screen.press('Aceptar');
    await screen.waitFor(TAMPERED);

    // Then
    const tampered = ['Abrir la bóveda', TAMPERED];
    await eventually(() => screen.texts).toEqual(tampered);
    await start();
    expect(screen.texts).toEqual(tampered);
  });

  it('given a device that does not let read, when unlocking, then the message has its detail', async () => {
    // Given
    storage.failsToRead = true;

    // When
    await ask(PASSPHRASE_A);
    await screen.press('Aceptar');

    // Then
    await screen.waitFor(
      'Esta acción no se puede hacer ahora. El dispositivo no dejó leer la copia de la bóveda. Vuelve a intentarlo.',
    );
  });

  async function start(): Promise<void> {
    access = await startAccess(storage);
    screen = await Screen.show(UnlockVault);
  }

  async function ask(passphrase: string): Promise<void> {
    await screen.write(PASSPHRASE, passphrase);
    await screen.press('Abrir');
    await eventually(() => dialogTexts().length).toBeGreaterThan(0);
  }

  function dialogTexts(): string[] {
    const paragraphs = screen.root.querySelectorAll('dialog[open] :is(h2, p, button)');
    return Array.from(paragraphs, ({ textContent }) => textContent.trim());
  }
});
