import { TestBed } from '@angular/core/testing';

import { History } from '../features/vault/history/model/history';
import { FIRST_PROTECTION, VaultHeader } from '../features/vault/vault-file/model/vault-header';
import { NONCE_SIZE, SALT_SIZE } from '../features/vault/vault-file/service/header-format';
import { HASH_SIZE, Libsodium } from '../features/vault/vault-file/service/libsodium';
import { VaultFile } from '../features/vault/vault-file/service/vault-file';
import { MIN_KEY_PASSES, VaultKey } from '../features/vault/vault-file/service/vault-key';
import { valueOf } from './results';

// Invented vaults for the tests (EST-39). They use the fewest passes, to be fast.

/** Frase A of the test cases. */
export const PASSPHRASE_A = 'Canci\u00F3n verde bajo la lluvia 27';
/** Frase A with the accent as a separate character. */
export const PASSPHRASE_A_WITH_SEPARATE_ACCENT = 'Cancio\u0301n verde bajo la lluvia 27';
/** Frase B of the test cases. */
export const PASSPHRASE_B = 'Siete faros miran al norte';

export const KEY_PASSES_POSITION = 71;

const SALT = Uint8Array.from({ length: SALT_SIZE }, (_, index) => index + 1);

export function testKey(passphrase = PASSPHRASE_A): VaultKey {
  return valueOf(VaultKey.derive(TestBed.inject(Libsodium), passphrase, SALT, MIN_KEY_PASSES));
}

export function testHeader(key: VaultKey, keyPasses = MIN_KEY_PASSES): VaultHeader {
  return {
    ...FIRST_PROTECTION,
    vaultId: '3f0c2a51-7c1e-4d6b-9a37-5b1d2e8f4c60',
    protectionId: 'a1b2c3d4-e5f6-4789-8abc-def012345678',
    keySalt: SALT,
    keyPasses,
    keyCheck: key.keyCheck,
    nonce: Uint8Array.from({ length: NONCE_SIZE }, (_, index) => index + 1),
  };
}

export function testCopy(passphrase = PASSPHRASE_A, history = History.EMPTY): Uint8Array {
  const key = testKey(passphrase);
  return TestBed.inject(VaultFile).write(testHeader(key), key, history);
}

/** Another copy with some bytes replaced, as whoever alters it on purpose would leave it. */
export function alter(
  copy: Uint8Array,
  position: number,
  value: ArrayLike<number>,
  recalculateChecksum: boolean,
): Uint8Array {
  const altered = copy.slice();
  altered.set(value, position);
  if (recalculateChecksum) {
    const end = altered.length - HASH_SIZE;
    altered.set(TestBed.inject(Libsodium).blake2b(altered.subarray(0, end)), end);
  }
  return altered;
}
