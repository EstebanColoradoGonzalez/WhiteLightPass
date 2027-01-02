import { Injectable, inject } from '@angular/core';

import { ErrorCode } from '../../../../shared/result/error-code';
import { ERROR_DETAILS } from '../../../../shared/result/error-messages';
import { Failure, Result, failure, success } from '../../../../shared/result/result';
import { History } from '../../history/model/history';
import { OpenedVault } from '../model/opened-vault';
import { VaultHeader } from '../model/vault-header';
import { padContent, readContent, writeContent } from './content-format';
import { ReadHeader, hasSignature, isNewerVersion, readHeader, writeHeader } from './header-format';
import { HASH_SIZE, Libsodium, TAG_SIZE } from './libsodium';
import { VaultKey } from './vault-key';

// RNF-07: the size only says which step the vault is in.
const SMALLEST_SIZE = 1_048_576;
const ENDING_SIZE = TAG_SIZE + HASH_SIZE;

/** Turns a history into an encrypted copy and back (COM-11). The format is in FORMAT.md. */
@Injectable({ providedIn: 'root' })
export class VaultFile {
  private readonly libsodium = inject(Libsodium);

  /** Writes a copy. The nonce of the header must be new in every save. */
  write(header: VaultHeader, key: VaultKey, history: History): Uint8Array {
    const headerBytes = writeHeader(header);
    const json = writeContent(history);
    const size = sizeFor(headerBytes.length + json.length + ENDING_SIZE);
    const content = padContent(json, size - headerBytes.length - ENDING_SIZE);
    this.libsodium.erase(json);
    const encrypted = key.encrypt(content, headerBytes, header.nonce);
    this.libsodium.erase(content);

    const copy = new Uint8Array(size);
    copy.set(headerBytes);
    copy.set(encrypted, headerBytes.length);
    copy.set(this.checksumOf(copy), size - HASH_SIZE);
    return copy;
  }

  /** Says what can be known of a copy without the master passphrase: rows 1 to 4 of FORMAT.md. */
  inspect(copy: Uint8Array): Result<VaultHeader> {
    const inspected = this.inspectWithSize(copy);
    return inspected.isSuccess ? success(inspected.value.header) : inspected;
  }

  /** Opens a copy, in the reading order of FORMAT.md. */
  open(copy: Uint8Array, passphrase: string): Result<OpenedVault> {
    const inspected = this.inspectWithSize(copy);
    if (!inspected.isSuccess) return inspected;
    const { header } = inspected.value;
    const derived = VaultKey.derive(this.libsodium, passphrase, header.keySalt, header.keyPasses);
    if (!derived.isSuccess) return derived;
    const key = derived.value;
    if (!key.matches(header.keyCheck)) {
      key.close();
      return failure(ErrorCode.IncorrectUnlock);
    }
    const history = this.readHistory(copy, inspected.value, key);
    if (!history) {
      key.close();
      return failure(ErrorCode.TamperedCopy);
    }
    return success(new OpenedVault(header, key, history));
  }

  private inspectWithSize(copy: Uint8Array): Result<ReadHeader> {
    const isWhole = hasValidSize(copy.length) && hasSignature(copy) && this.hasValidChecksum(copy);
    if (!isWhole) return failure(ErrorCode.TamperedCopy);
    if (isNewerVersion(copy)) return newerAppNeeded();
    const read = readHeader(copy, copy.length - ENDING_SIZE);
    if (!read) return failure(ErrorCode.TamperedCopy);
    // US-013 builds the key file. Until then, a copy that needs it comes from a newer application.
    return read.header.requiresKeyFile ? newerAppNeeded() : success(read);
  }

  private readHistory(
    copy: Uint8Array,
    { header, size }: ReadHeader,
    key: VaultKey,
  ): History | null {
    const encrypted = copy.subarray(size, copy.length - HASH_SIZE);
    const content = key.decrypt(encrypted, copy.subarray(0, size), header.nonce);
    if (!content) return null;
    try {
      return readContent(content);
    } finally {
      this.libsodium.erase(content);
    }
  }

  // The BLAKE2b of everything before it. Finds damage without a key.
  private checksumOf(copy: Uint8Array): Uint8Array {
    return this.libsodium.blake2b(copy.subarray(0, copy.length - HASH_SIZE));
  }

  private hasValidChecksum(copy: Uint8Array): boolean {
    return this.libsodium.areEqual(this.checksumOf(copy), copy.slice(copy.length - HASH_SIZE));
  }
}

function newerAppNeeded(): Failure {
  return failure(ErrorCode.StateNotAllowed, ERROR_DETAILS.newerAppNeeded);
}

function hasValidSize(size: number): boolean {
  return size >= SMALLEST_SIZE && Number.isInteger(Math.log2(size));
}

function sizeFor(needed: number): number {
  let size = SMALLEST_SIZE;
  while (size < needed) size *= 2;
  return size;
}
