import { ERROR_DETAILS } from '../../../../shared/result/error-messages';
import { ErrorCode } from '../../../../shared/result/error-code';
import { Result, failure, success } from '../../../../shared/result/result';
import { Libsodium } from './libsodium';

/** The fewest passes of Argon2id that a copy may ask for. */
export const MIN_KEY_PASSES = 3;
/** The most passes. Without it, whoever alters a copy chooses how long the device works. */
export const MAX_KEY_PASSES = 512;

const ENCRYPTION_KEY_LABEL = 'WhiteLightPass/v1/encryption-key';
const KEY_CHECK_LABEL = 'WhiteLightPass/v1/key-check';

/** The key of an open vault. The browser has no protected memory, so it is only erased when closed. */
export class VaultKey {
  readonly #libsodium: Libsodium;
  readonly #encryptionKey: Uint8Array;
  #isClosed = false;

  private constructor(
    libsodium: Libsodium,
    encryptionKey: Uint8Array,
    /** Proves that a passphrase is the right one. Goes in the header, in sight of anyone. */
    readonly keyCheck: Uint8Array,
  ) {
    this.#libsodium = libsodium;
    this.#encryptionKey = encryptionKey;
  }

  /** Calculates the key. Slow on purpose: that is what stops whoever tries to guess (RNF-03). */
  static derive(
    libsodium: Libsodium,
    passphrase: string,
    salt: Uint8Array,
    passes: number,
  ): Result<VaultKey> {
    if (passes < MIN_KEY_PASSES || passes > MAX_KEY_PASSES)
      throw new RangeError('Passes out of range');
    const passphraseBytes = toBytes(passphrase);
    const accessKey = libsodium.argon2id(passphraseBytes, salt, passes);
    libsodium.erase(passphraseBytes);
    if (!accessKey) return failure(ErrorCode.StateNotAllowed, ERROR_DETAILS.notEnoughMemory);

    const label = new TextEncoder();
    const encryptionKey = libsodium.blake2b(label.encode(ENCRYPTION_KEY_LABEL), accessKey);
    const keyCheck = libsodium.blake2b(label.encode(KEY_CHECK_LABEL), accessKey);
    libsodium.erase(accessKey);
    return success(new VaultKey(libsodium, encryptionKey, keyCheck));
  }

  matches(keyCheck: Uint8Array): boolean {
    return this.#libsodium.areEqual(this.keyCheck, keyCheck);
  }

  encrypt(content: Uint8Array, associatedData: Uint8Array, nonce: Uint8Array): Uint8Array {
    return this.#libsodium.encrypt(content, associatedData, nonce, this.#openKey());
  }

  decrypt(encrypted: Uint8Array, associatedData: Uint8Array, nonce: Uint8Array): Uint8Array | null {
    return this.#libsodium.decrypt(encrypted, associatedData, nonce, this.#openKey());
  }

  close(): void {
    this.#isClosed = true;
    this.#libsodium.erase(this.#encryptionKey);
  }

  toJSON(): string {
    return 'VaultKey';
  }

  // An erased key would encrypt with zeros.
  #openKey(): Uint8Array {
    if (this.#isClosed) throw new Error('The key was already forgotten');
    return this.#encryptionKey;
  }
}

// Each language treats a lone surrogate in its own way, so it becomes U+FFFD before anything else.
function toBytes(passphrase: string): Uint8Array {
  return new TextEncoder().encode(passphrase.toWellFormed().normalize('NFC'));
}
