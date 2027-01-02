import { ErrorCode } from '../../../../shared/result/error-code';
import { ERROR_DETAILS } from '../../../../shared/result/error-messages';
import { InMemoryDeviceStorage } from '../../../../testing/in-memory-device-storage';
import { errorOf, valueOf } from '../../../../testing/results';
import { startAccess } from '../../../../testing/test-device';
import {
  KEY_PASSES_POSITION,
  PASSPHRASE_A,
  PASSPHRASE_A_WITH_SEPARATE_ACCENT,
  PASSPHRASE_B,
  alter,
  testCopy,
} from '../../../../testing/test-vault';
import { INITIAL_DEVICE_DATA } from '../../../vault/storage/model/device-data';
import { Access } from './access';

const ACCEPTED = { acceptsNoRecovery: true, acceptsBrowserRisk: true };
const NO_RECOVERY =
  'Sin la frase maestra, nadie podrá recuperar la bóveda. No hay pistas ni otra forma de abrirla.';
const BROWSER_RISK =
  'En un navegador web no se puede garantizar que el equipo no guarde secretos descifrados.';
const MIDDLE_POSITION = 524_288;

describe('Access', () => {
  let storage: InMemoryDeviceStorage;

  beforeEach(() => (storage = new InMemoryDeviceStorage()));

  it('given a device without a vault, when creating it, then it is saved and open', async () => {
    // Given
    const access = await startAccess(storage);

    // When
    const result = await access.create(PASSPHRASE_A, ACCEPTED);

    // Then
    expect(valueOf(result)).toBe('OPEN');
    expect(access.state()).toBe('OPEN');
    expect(storage.vaultCopy).not.toBeNull();
    expect(storage.deviceData).toEqual({ ...INITIAL_DEVICE_DATA, accessState: 'LOCKED' });
  });

  // US-001 QA-02, QA-10
  it.each([
    [false, false, [NO_RECOVERY, BROWSER_RISK]],
    [true, false, [BROWSER_RISK]],
    [false, true, [NO_RECOVERY]],
  ])(
    'given the warnings accepted as %s and %s, when creating, then the missing ones are asked and nothing is saved',
    async (acceptsNoRecovery, acceptsBrowserRisk, missing) => {
      // Given
      const access = await startAccess(storage);

      // When
      const result = await access.create(PASSPHRASE_A, { acceptsNoRecovery, acceptsBrowserRisk });

      // Then
      expect(errorOf(result)?.code).toBe(ErrorCode.MissingConfirmation);
      expect(errorOf(result)?.details).toEqual(missing);
      expectNoVault(access);
    },
  );

  it('given an empty passphrase, when creating, then it is asked before the warnings', async () => {
    // Given
    const access = await startAccess(storage);

    // When
    const result = await access.create('', { acceptsNoRecovery: false, acceptsBrowserRisk: false });

    // Then
    expect(errorOf(result)?.code).toBe(ErrorCode.InvalidData);
    expect(errorOf(result)?.details).toEqual(['Falta la frase maestra']);
    expectNoVault(access);
  });

  // US-001 QA-04
  it.each(['a', ' ', 'Ñandú 🐎 çedilla'])(
    'given the passphrase "%s", when creating and coming back, then it opens',
    async (passphrase) => {
      // Given
      await createVault(passphrase);
      const access = await startAccess(storage);

      // When
      const result = await access.unlock(passphrase, true);

      // Then
      expect(valueOf(result)).toBe('OPEN');
    },
  );

  // US-001 QA-04
  it('given spaces at the ends, when creating and coming back, then they count', async () => {
    // Given
    await createVault('  Siete faros  ');
    const access = await startAccess(storage);

    // When
    const withoutSpaces = await access.unlock('Siete faros', true);
    const withSpaces = await access.unlock('  Siete faros  ', true);

    // Then
    expect(errorOf(withoutSpaces)?.code).toBe(ErrorCode.IncorrectUnlock);
    expect(valueOf(withSpaces)).toBe('OPEN');
  });

  // US-001 QA-04
  it('given a thousand characters, when creating and coming back, then none is cut', async () => {
    // Given
    const passphrase = 'Siete faros miran al norte '.repeat(38).slice(0, 1_000);
    await createVault(passphrase);
    const access = await startAccess(storage);

    // When
    const cut = await access.unlock(passphrase.slice(0, -1), true);
    const whole = await access.unlock(passphrase, true);

    // Then
    expect(passphrase.length).toBe(1_000);
    expect(errorOf(cut)?.code).toBe(ErrorCode.IncorrectUnlock);
    expect(valueOf(whole)).toBe('OPEN');
  });

  // US-001 QA-05
  it('given an open vault, when starting again, then it is locked and another cannot be created', async () => {
    // Given
    await createVault();
    const copy = storage.vaultCopy;

    // When
    const access = await startAccess(storage);
    const state = access.state();
    const result = await access.create(PASSPHRASE_B, ACCEPTED);

    // Then
    expect(state).toBe('LOCKED');
    expect(errorOf(result)?.code).toBe(ErrorCode.VaultAlreadyExists);
    expect(storage.vaultCopy).toEqual(copy);
  });

  it('given an open vault, when locking it, then it needs the passphrase again', async () => {
    // Given
    const access = await createVault();

    // When
    const locked = await access.lock();
    const lockedAgain = await access.lock();

    // Then
    expect(valueOf(locked)).toBe('LOCKED');
    expect(valueOf(lockedAgain)).toBe('LOCKED');
    expect(errorOf(await access.unlock(PASSPHRASE_B, true))?.code).toBe(ErrorCode.IncorrectUnlock);
    expect(valueOf(await access.unlock(PASSPHRASE_A, true))).toBe('OPEN');
  });

  it('given an open vault, when unlocking it again, then it answers the same', async () => {
    // Given
    const access = await createVault();

    // When
    const result = await access.unlock(PASSPHRASE_B, true);

    // Then
    expect(valueOf(result)).toBe('OPEN');
  });

  it('given a device without a vault, when unlocking or locking, then the state does not allow it', async () => {
    // Given
    const access = await startAccess(storage);

    // When
    const unlocked = await access.unlock(PASSPHRASE_A, true);
    const locked = await access.lock();

    // Then
    expect(errorOf(unlocked)?.code).toBe(ErrorCode.StateNotAllowed);
    expect(errorOf(locked)?.code).toBe(ErrorCode.StateNotAllowed);
  });

  // US-001 QA-10
  it('given a locked vault, when the warning was not accepted, then it is asked every time', async () => {
    // Given
    await createVault();
    const access = await startAccess(storage);

    // When
    const first = await access.unlock(PASSPHRASE_A, false);
    await access.unlock(PASSPHRASE_A, true);
    await access.lock();
    const second = await access.unlock(PASSPHRASE_A, false);

    // Then
    for (const result of [first, second]) {
      expect(errorOf(result)?.code).toBe(ErrorCode.MissingConfirmation);
      expect(errorOf(result)?.details).toEqual([BROWSER_RISK]);
    }
    expect(access.state()).toBe('LOCKED');
  });

  // US-001 QA-08
  it.each([
    PASSPHRASE_B,
    'canción verde bajo la lluvia 27',
    'Cancion verde bajo la lluvia 27',
    'Canción verde bajo la lluvia 27 ',
    'Canción verde bajo la lluvia 2',
  ])('given a locked vault, when giving "%s", then it stays locked', async (passphrase) => {
    // Given
    await createVault();
    const access = await startAccess(storage);

    // When
    const result = await access.unlock(passphrase, true);

    // Then
    expect(errorOf(result)?.code).toBe(ErrorCode.IncorrectUnlock);
    expect(errorOf(result)?.details).toEqual([]);
    expect(access.state()).toBe('LOCKED');
  });

  // US-001 QA-08
  it('given a locked vault, when giving an empty passphrase, then it is asked and not called incorrect', async () => {
    // Given
    await createVault();
    const access = await startAccess(storage);

    // When
    const result = await access.unlock('', false);

    // Then
    expect(errorOf(result)?.code).toBe(ErrorCode.InvalidData);
    expect(errorOf(result)?.details).toEqual(['Falta la frase maestra']);
  });

  // US-001 QA-09
  it('given twenty incorrect attempts, when giving the right passphrase, then it opens', async () => {
    // Given
    await createVault();
    const access = await startAccess(storage);
    for (let attempt = 1; attempt <= 20; attempt++) {
      const incorrect = await access.unlock(PASSPHRASE_B, true);
      expect(errorOf(incorrect)?.code).toBe(ErrorCode.IncorrectUnlock);
    }

    // When
    const result = await access.unlock(PASSPHRASE_A, true);

    // Then
    expect(valueOf(result)).toBe('OPEN');
  });

  // US-001 QA-12
  it.each(['copy', 'device data'])(
    'given a device that cannot save the %s, when creating, then there is no vault and it can be retried',
    async (what) => {
      // Given
      const access = await startAccess(storage);
      storage.failsToSaveCopy = what === 'copy';
      storage.failsToSaveDeviceData = what === 'device data';

      // When
      const failed = await access.create(PASSPHRASE_A, ACCEPTED);

      // Then
      expect(errorOf(failed)?.code).toBe(ErrorCode.NotSaved);
      expectNoVault(access);
      const restarted = await startAccess(storage);
      expect(restarted.state()).toBe('NO_VAULT');
      storage.failsToSaveCopy = false;
      storage.failsToSaveDeviceData = false;
      expect(valueOf(await restarted.create(PASSPHRASE_A, ACCEPTED))).toBe('OPEN');
    },
  );

  it('given settings from before, when the copy is not saved, then the device data are put back', async () => {
    // Given
    const previous = { ...INITIAL_DEVICE_DATA, lockMinutes: 12 };
    storage.deviceData = previous;
    storage.failsToSaveCopy = true;
    const access = await startAccess(storage);

    // When
    await access.create(PASSPHRASE_A, ACCEPTED);

    // Then
    expect(storage.deviceData).toEqual(previous);
  });

  // US-001 QA-14
  it.each([
    [PASSPHRASE_A, PASSPHRASE_A_WITH_SEPARATE_ACCENT],
    [PASSPHRASE_A_WITH_SEPARATE_ACCENT, PASSPHRASE_A],
  ])(
    'given a vault of "%s", when the accent is written in another way, then it opens',
    async (creates, opens) => {
      // Given
      await createVault(creates);
      const access = await startAccess(storage);

      // When
      const result = await access.unlock(opens, true);

      // Then
      expect(valueOf(result)).toBe('OPEN');
    },
  );

  // US-001 QA-15
  it('given a copy with a changed byte, when unlocking it, then it is tampered also after a restart', async () => {
    // Given
    const access = await startAccess(storage);
    const copy = testCopy();
    const altered = alter(copy, MIDDLE_POSITION, [copy[MIDDLE_POSITION] ^ 1], false);
    storage.vaultCopy = altered;
    const withCopy = await startAccess(storage);
    const before = withCopy.state();

    // When
    const result = await withCopy.unlock(PASSPHRASE_A, true);

    // Then
    expect(access.state()).toBe('NO_VAULT');
    expect(before).toBe('LOCKED');
    expect(errorOf(result)?.code).toBe(ErrorCode.TamperedCopy);
    expect(withCopy.state()).toBe('TAMPERED_COPY');
    const restarted = await startAccess(storage);
    expect(restarted.state()).toBe('TAMPERED_COPY');
    const again = await restarted.unlock(PASSPHRASE_A, true);
    expect(errorOf(again)?.code).toBe(ErrorCode.TamperedCopy);
    const another = await restarted.create(PASSPHRASE_A, ACCEPTED);
    expect(errorOf(another)?.code).toBe(ErrorCode.VaultAlreadyExists);
    expect(storage.vaultCopy).toEqual(altered);
  });

  // Own case of the plan: whoever alters the passes does not choose how long the device works.
  it('given a copy that asks for 513 passes, when unlocking it, then it is tampered and not changed', async () => {
    // Given
    await startAccess(storage);
    const altered = alter(testCopy(), KEY_PASSES_POSITION, [0, 0, 2, 1], true);
    storage.vaultCopy = altered;
    const access = await startAccess(storage);

    // When
    const result = await access.unlock(PASSPHRASE_A, true);

    // Then
    expect(errorOf(result)?.code).toBe(ErrorCode.TamperedCopy);
    expect(access.state()).toBe('TAMPERED_COPY');
    expect(storage.deviceData?.accessState).toBe('TAMPERED_COPY');
    expect(storage.vaultCopy).toEqual(altered);
  });

  // US-001 QA-15
  it('given a tampered copy, when it is shown, then it is already saved', async () => {
    // Given
    storage.vaultCopy = new Uint8Array([1, 2, 3]);
    const access = await startAccess(storage);
    const states: string[] = [];
    const write = storage.writeDeviceData.bind(storage);
    vi.spyOn(storage, 'writeDeviceData').mockImplementation((data) => {
      states.push(access.state());
      return write(data);
    });

    // When
    await access.unlock(PASSPHRASE_A, true);

    // Then
    expect(states).toEqual(['LOCKED']);
    expect(access.state()).toBe('TAMPERED_COPY');
  });

  it('given a tampered copy, when the state cannot be saved, then the error is the same', async () => {
    // Given
    storage.vaultCopy = new Uint8Array([1, 2, 3]);
    storage.failsToSaveDeviceData = true;
    const access = await startAccess(storage);

    // When
    const result = await access.unlock(PASSPHRASE_A, true);

    // Then
    expect(errorOf(result)?.code).toBe(ErrorCode.TamperedCopy);
    expect(access.state()).toBe('TAMPERED_COPY');
  });

  it('given a copy of a newer version, when unlocking it, then it asks to update and stays locked', async () => {
    // Given
    await startAccess(storage);
    storage.vaultCopy = alter(testCopy(), 8, [0, 2], true);
    const access = await startAccess(storage);

    // When
    const result = await access.unlock(PASSPHRASE_A, true);

    // Then
    expect(errorOf(result)?.code).toBe(ErrorCode.StateNotAllowed);
    expect(errorOf(result)?.details).toEqual([ERROR_DETAILS.newerAppNeeded]);
    expect(access.state()).toBe('LOCKED');
    expect(storage.deviceData).toBeNull();
  });

  it('given a device that does not let read, when starting, then it is locked and offers no new vault', async () => {
    // Given
    storage.failsToRead = true;
    const access = await startAccess(storage);

    // When
    const result = await access.unlock(PASSPHRASE_A, true);

    // Then
    expect(access.state()).toBe('LOCKED');
    expect(errorOf(result)?.code).toBe(ErrorCode.StateNotAllowed);
    expect(errorOf(result)?.details).toEqual([ERROR_DETAILS.copyNotReadable]);
  });

  // US-001 QA-19: what a sudden end between the two writes leaves.
  it.each(['LOCKED', 'TAMPERED_COPY'] as const)(
    'given device data that say %s without a copy, when starting, then there is no vault',
    async (accessState) => {
      // Given
      storage.deviceData = { ...INITIAL_DEVICE_DATA, accessState };

      // When
      const access = await startAccess(storage);

      // Then
      expect(access.state()).toBe('NO_VAULT');
    },
  );

  it.each([null, 'NO_VAULT', 'LOCKED'] as const)(
    'given a copy and device data that say %s, when starting, then it is locked',
    async (accessState) => {
      // Given
      storage.vaultCopy = new Uint8Array([1]);
      storage.deviceData = accessState && { ...INITIAL_DEVICE_DATA, accessState };

      // When
      const access = await startAccess(storage);

      // Then
      expect(access.state()).toBe('LOCKED');
    },
  );

  it('given two requests at once, when creating, then only one vault is made', async () => {
    // Given
    const access = await startAccess(storage);

    // When
    const results = await Promise.all([
      access.create(PASSPHRASE_A, ACCEPTED),
      access.create(PASSPHRASE_B, ACCEPTED),
    ]);

    // Then
    expect(results.map((result) => errorOf(result)?.code)).toEqual([
      undefined,
      ErrorCode.VaultAlreadyExists,
    ]);
    expect(storage.copyWriteCount).toBe(1);
  });

  async function createVault(passphrase = PASSPHRASE_A): Promise<Access> {
    const access = await startAccess(storage);
    valueOf(await access.create(passphrase, ACCEPTED));
    return access;
  }

  function expectNoVault(access: Access): void {
    expect(access.state()).toBe('NO_VAULT');
    expect(storage.vaultCopy).toBeNull();
    expect(storage.deviceData).toBeNull();
  }
});
