import { eventually } from '../../../../testing/eventually';
import { InMemoryDeviceStorage } from '../../../../testing/in-memory-device-storage';
import { Screen } from '../../../../testing/screen';
import { startAccess } from '../../../../testing/test-device';
import { PASSPHRASE_A, PASSPHRASE_B } from '../../../../testing/test-vault';
import { Access } from '../../shared/service/access';
import { CreateVault } from './create-vault';

const PASSPHRASE = 'Frase maestra';
const REPETITION = 'Repetir la frase maestra';
const WARNINGS = [
  'Antes de crear la bóveda',
  'Sin la frase maestra, nadie podrá recuperar la bóveda. No hay pistas ni otra forma de abrirla.',
  'En un navegador web no se puede garantizar que el equipo no guarde secretos descifrados.',
  'Aceptar',
  'Cancelar',
];
const NOT_SAVED =
  'La bóveda no se guardó en este dispositivo. Puede que falte espacio: libéralo y vuelve a intentarlo.';

describe('CreateVault', () => {
  let storage: InMemoryDeviceStorage;
  let access: Access;
  let screen: Screen;

  beforeEach(async () => {
    storage = new InMemoryDeviceStorage();
    access = await startAccess(storage);
    screen = await Screen.show(CreateVault);
  });

  // US-001 QA-01
  it('given the screen, when it appears, then it has the agreed texts and hides what is written', () => {
    // Given, When, Then
    expect(screen.texts).toEqual(['Crear la bóveda', PASSPHRASE, REPETITION, 'Crear', 'Volver']);
    expect(screen.field(PASSPHRASE).type).toBe('password');
    expect(screen.field(REPETITION).type).toBe('password');
  });

  // US-001 QA-01
  it.each([
    [PASSPHRASE, 'Ver la frase maestra', 'Ocultar la frase maestra'],
    [REPETITION, 'Ver la repetición', 'Ocultar la repetición'],
  ])(
    'given the field "%s", when pressing its button, then it shows and hides what is written',
    async (label, show, hide) => {
      // Given
      const title = screen.button(show).title;

      // When
      await screen.press(show);
      const shown = screen.field(label).type;
      const titleWhenShown = screen.button(hide).title;
      await screen.press(hide);

      // Then
      expect([title, titleWhenShown]).toEqual([show, hide]);
      expect(shown).toBe('text');
      expect(screen.field(label).type).toBe('password');
    },
  );

  // US-001 QA-01, QA-10
  it('given two equal passphrases, when accepting the warnings, then the vault is open', async () => {
    // Given
    await writeBoth(PASSPHRASE_A, PASSPHRASE_A);

    // When
    await create();
    const warnings = dialogTexts();
    const whileAsking = access.state();
    await screen.press('Aceptar');
    const isStillAsking = dialogTexts().length > 0;
    await eventually(() => access.state()).toBe('OPEN');

    // Then
    expect(warnings).toEqual(WARNINGS);
    expect(whileAsking).toBe('NO_VAULT');
    expect(isStillAsking).toBe(false);
    expect(storage.vaultCopy).not.toBeNull();
    await eventually(() => screen.field(PASSPHRASE).value).toBe('');
  });

  // US-001 QA-02, QA-10
  it('given the warnings, when cancelling them, then there is no vault and they are asked again', async () => {
    // Given
    await writeBoth(PASSPHRASE_A, PASSPHRASE_A);
    await create();

    // When
    await screen.press('Cancelar');

    // Then
    expect(dialogTexts()).toEqual([]);
    expect(screen.field(PASSPHRASE).value).toBe(PASSPHRASE_A);
    expect(access.state()).toBe('NO_VAULT');
    expect(storage.vaultCopy).toBeNull();
    await create();
    expect(dialogTexts()).toEqual(WARNINGS);
  });

  // US-001 QA-02
  it('given the warnings, when pressing Escape and starting again, then there is no vault', async () => {
    // Given
    await writeBoth(PASSPHRASE_A, PASSPHRASE_A);
    await create();

    // When
    screen.root.querySelector('dialog')?.dispatchEvent(new Event('cancel', { cancelable: true }));
    await eventually(dialogTexts).toEqual([]);
    const stateAfterEscape = access.state();
    access = await startAccess(storage);

    // Then
    expect(stateAfterEscape).toBe('NO_VAULT');
    expect(access.state()).toBe('NO_VAULT');
    expect(storage.vaultCopy).toBeNull();
  });

  // US-001 QA-03
  it.each([
    ['', '', PASSPHRASE, 'Falta la frase maestra'],
    ['', PASSPHRASE_B, PASSPHRASE, 'Falta la frase maestra'],
    ['Siete faros miran al norte', '', REPETITION, 'No coinciden'],
    ['Siete faros miran al norte', 'Siete faros miran al nrote', REPETITION, 'No coinciden'],
    ['Siete faros miran al norte', 'siete faros miran al norte', REPETITION, 'No coinciden'],
    ['Siete faros miran al norte', 'Siete faros miran al norte ', REPETITION, 'No coinciden'],
  ])(
    'given "%s" and "%s", when creating, then the reason is next to "%s" and nothing else is asked',
    async (passphrase, repetition, label, reason) => {
      // Given
      await writeBoth(passphrase, repetition);

      // When
      await create(() => screen.reasonOf(label) !== null);

      // Then
      const other = label === PASSPHRASE ? REPETITION : PASSPHRASE;
      expect(screen.reasonOf(label)).toBe(reason);
      expect(screen.reasonOf(other)).toBeNull();
      expect(dialogTexts()).toEqual([]);
      expect(storage.vaultCopy).toBeNull();

      // When, Then: it goes away when writing in that field.
      await screen.write(label, 'a');
      expect(screen.reasonOf(label)).toBeNull();
    },
  );

  // US-001 QA-12
  it('given a device that cannot save, when creating, then it says so and can be retried', async () => {
    // Given
    storage.failsToSaveCopy = true;
    await writeBoth(PASSPHRASE_A, PASSPHRASE_A);
    await create();
    await screen.press('Aceptar');
    await screen.waitFor(NOT_SAVED);
    const afterFailure = access.state();

    // When
    storage.failsToSaveCopy = false;
    await create();
    const textsWhenRetrying = screen.texts;
    await screen.press('Aceptar');
    await eventually(() => access.state()).toBe('OPEN');

    // Then
    expect(afterFailure).toBe('NO_VAULT');
    expect(textsWhenRetrying).not.toContain(NOT_SAVED);
  });

  it('given a vault made meanwhile, when creating another, then it says that there is one', async () => {
    // Given
    await access.create(PASSPHRASE_A, { acceptsNoRecovery: true, acceptsBrowserRisk: true });
    await writeBoth(PASSPHRASE_B, PASSPHRASE_B);

    // When
    await screen.press('Crear');

    // Then
    await screen.waitFor('Ya hay una bóveda en este dispositivo.');
  });

  it('given a creation in progress, when pressing again, then it says that it works and ignores it', async () => {
    // Given
    await writeBoth(PASSPHRASE_A, PASSPHRASE_A);
    await create();
    await screen.press('Aceptar');

    // When
    const texts = screen.texts;
    const areDisabled = [screen.button('Crear').disabled, screen.button('Volver').disabled];
    screen.root.querySelector('form')?.dispatchEvent(new Event('submit', { cancelable: true }));
    await eventually(() => access.state()).toBe('OPEN');

    // Then
    expect(texts).toContain('Creando la bóveda…');
    expect(areDisabled).toEqual([true, true]);
    expect(storage.copyWriteCount).toBe(1);
    expect(dialogTexts()).toEqual([]);
  });

  async function writeBoth(passphrase: string, repetition: string): Promise<void> {
    await screen.write(PASSPHRASE, passphrase);
    await screen.write(REPETITION, repetition);
  }

  async function create(isDone = () => dialogTexts().length > 0): Promise<void> {
    await screen.press('Crear');
    await eventually(isDone).toBe(true);
  }

  function dialogTexts(): string[] {
    const paragraphs = screen.root.querySelectorAll('dialog[open] :is(h2, p, button)');
    return Array.from(paragraphs, ({ textContent }) => textContent.trim());
  }
});
