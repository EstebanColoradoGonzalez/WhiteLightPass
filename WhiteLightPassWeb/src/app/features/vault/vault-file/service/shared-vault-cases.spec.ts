import { TestBed } from '@angular/core/testing';

import { ErrorCode } from '../../../../shared/result/error-code';
import { ERROR_DETAILS } from '../../../../shared/result/error-messages';
import { Result } from '../../../../shared/result/result';
import { errorOf, valueOf } from '../../../../testing/results';
import { readSharedVaultCases } from '../../../../testing/shared-vault-case';
import { alter } from '../../../../testing/test-vault';
import { VaultHeader } from '../model/vault-header';
import { HASH_SIZE, Libsodium } from './libsodium';
import { VaultFile } from './vault-file';

const FIRST_PREVIOUS_FILE_ID_POSITION = 133;

/** Goes through every folder of shared-test-cases/vault-file (EST-36). */
describe('shared vault cases', () => {
  const cases = readSharedVaultCases();
  let vaultFile: VaultFile;
  let libsodium: Libsodium;

  beforeEach(async () => {
    vaultFile = TestBed.inject(VaultFile);
    libsodium = TestBed.inject(Libsodium);
    await libsodium.ready;
  });

  // US-001 QA-20
  it('given the shared folder, when listing it, then the case with every name is there', () => {
    // Given, When, Then
    expect(cases.map(({ name }) => name)).toContain('all-names');
  });

  describe.each(cases)('$name', (shared) => {
    // US-001 QA-14, QA-20
    it.each(shared.opensWith)(
      'given the shared copy, when opening it with "%s", then it has the expected data',
      (passphrase) => {
        // Given, When
        const { header } = valueOf(vaultFile.open(shared.copy, passphrase));

        // Then
        expect({ signature: 'WLPVAULT', formatVersion: 1, ...asShared(header) }).toEqual(
          shared.header,
        );
        expect(contentOf(shared.copy, header, passphrase).changes).toEqual(shared.changes);
      },
    );

    // US-001 QA-08, QA-20
    it.each(shared.doesNotOpenWith)(
      'given the shared copy, when opening it with "%s", then it is incorrect',
      (passphrase) => {
        // Given, When
        const result = vaultFile.open(shared.copy, passphrase);

        // Then
        expect(errorOf(result)?.code).toBe(ErrorCode.IncorrectUnlock);
      },
    );

    // EST-41
    it('given the shared copy, when writing it again, then it has the same names and values', () => {
      // Given
      const [passphrase] = shared.opensWith;
      const vault = valueOf(vaultFile.open(shared.copy, passphrase));

      // When
      const written = vaultFile.write(vault.header, vault.key, vault.history);

      // Then
      const headerSize = headerSizeOf(vault.header);
      expect(written.length).toBe(shared.copy.length);
      expect(written.slice(0, headerSize)).toEqual(shared.copy.slice(0, headerSize));
      const content = contentOf(written, vault.header, passphrase);
      expect(Object.keys(content)).toEqual(['changes', 'padding']);
      // As text, to compare also the order of the names: FORMAT.md fixes it when writing.
      expect(JSON.stringify(content.changes)).toBe(JSON.stringify(shared.changes));
    });

    // US-001 QA-15
    it('given each alteration of the shared copy, when opening it, then it gives the expected result', () => {
      // Given
      const expected = shared.alterations.map(({ name, expected }) => [name, expected]);

      // When
      const results = shared.alterations.map((it) => {
        const altered = alter(shared.copy, it.position, fromHex(it.value), it.recalculateChecksum);
        return [it.name, nameOf(vaultFile.open(altered, shared.opensWith[0]))];
      });

      // Then
      expect(results.length).toBeGreaterThan(0);
      expect(results).toEqual(expected);
    });
  });

  // Decrypts on its own, so the names are compared as they are in the copy and not as the application reads them.
  function contentOf(copy: Uint8Array, header: VaultHeader, passphrase: string) {
    const bytes = new TextEncoder();
    const phrase = bytes.encode(passphrase.normalize('NFC'));
    const accessKey = libsodium.argon2id(phrase, header.keySalt, header.keyPasses);
    const key = libsodium.blake2b(bytes.encode('WhiteLightPass/v1/encryption-key'), accessKey);
    const size = headerSizeOf(header);
    const encrypted = copy.slice(size, copy.length - HASH_SIZE);
    const content = libsodium.decrypt(encrypted, copy.slice(0, size), header.nonce, key);
    return JSON.parse(new TextDecoder().decode(content ?? new Uint8Array()));
  }
});

function nameOf(result: Result<unknown>): string {
  const error = errorOf(result);
  if (!error) return 'OPEN';
  if (error.code === ErrorCode.TamperedCopy) return 'TAMPERED';
  if (error.code === ErrorCode.IncorrectUnlock) return 'WRONG_PASSPHRASE';
  if (error.details[0] === ERROR_DETAILS.newerAppNeeded) return 'NEEDS_NEWER_APP';
  return error.fullMessage;
}

/** The header as case.json writes it. */
function asShared(header: VaultHeader) {
  return {
    ...header,
    keySalt: toHex(header.keySalt),
    keyCheck: toHex(header.keyCheck),
    nonce: toHex(header.nonce),
  };
}

function headerSizeOf({ previousFileIds }: VaultHeader): number {
  return previousFileIds.reduce(
    (sum, id) => sum + 2 + new TextEncoder().encode(id).length,
    FIRST_PREVIOUS_FILE_ID_POSITION,
  );
}

function toHex(bytes: Uint8Array): string {
  return Array.from(bytes, (byte) => byte.toString(16).padStart(2, '0')).join('');
}

function fromHex(text: string): number[] {
  return Array.from(text.match(/../g) ?? [], (byte) => parseInt(byte, 16));
}
