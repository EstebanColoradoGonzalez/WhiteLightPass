import { Injectable } from '@angular/core';
import sodium from 'libsodium-wrappers-sumo';

export const TAG_SIZE = 16;
export const HASH_SIZE = 32;

const KEY_SIZE = 32;
const KEY_MEMORY_BYTES = 67_108_864;

/** The functions of libsodium that FORMAT.md uses. The only class that calls it. */
@Injectable({ providedIn: 'root' })
export class Libsodium {
  /** Nothing else of this class can be used before. */
  readonly ready: Promise<void> = sodium.ready;

  /** Answers null if the browser does not give the memory: libsodium only fails here for that reason. */
  argon2id(passphrase: Uint8Array, salt: Uint8Array, passes: number): Uint8Array | null {
    const version13 = sodium.crypto_pwhash_ALG_ARGON2ID13;
    try {
      return sodium.crypto_pwhash(KEY_SIZE, passphrase, salt, passes, KEY_MEMORY_BYTES, version13);
    } catch {
      return null;
    }
  }

  /** BLAKE2b-256. */
  blake2b(message: Uint8Array, key: Uint8Array | null = null): Uint8Array {
    return sodium.crypto_generichash(HASH_SIZE, message, key);
  }

  /** XChaCha20-Poly1305. The tag goes after the encrypted content. */
  encrypt(
    content: Uint8Array,
    associatedData: Uint8Array,
    nonce: Uint8Array,
    key: Uint8Array,
  ): Uint8Array {
    return sodium.crypto_aead_xchacha20poly1305_ietf_encrypt(
      content,
      associatedData,
      null,
      nonce,
      key,
    );
  }

  /** Answers null if the content or the associated data are not the ones that were encrypted. */
  decrypt(
    encrypted: Uint8Array,
    associatedData: Uint8Array,
    nonce: Uint8Array,
    key: Uint8Array,
  ): Uint8Array | null {
    try {
      return sodium.crypto_aead_xchacha20poly1305_ietf_decrypt(
        null,
        encrypted,
        associatedData,
        nonce,
        key,
      );
    } catch {
      return null;
    }
  }

  /** Compares in constant time. */
  areEqual(first: Uint8Array, second: Uint8Array): boolean {
    return first.length === second.length && sodium.memcmp(first, second);
  }

  erase(secret: Uint8Array): void {
    sodium.memzero(secret);
  }
}
