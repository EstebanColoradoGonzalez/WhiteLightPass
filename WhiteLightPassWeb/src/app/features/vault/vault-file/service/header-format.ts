import { VaultHeader } from '../model/vault-header';
import { MAX_KEY_PASSES, MIN_KEY_PASSES } from './vault-key';

export const SALT_SIZE = 16;
export const NONCE_SIZE = 24;

const KEY_CHECK_SIZE = 32;
const UUID_SIZE = 16;
const ID_LENGTH_SIZE = 2;
const CURRENT_VERSION = 1;
const MAX_UNSIGNED_SHORT = 0xffff;
const RANDOM_UUID = /^[0-9a-f]{8}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/;
const SIGNATURE = new TextEncoder().encode('WLPVAULT');

/** Where each value begins, as FORMAT.md says. */
const POSITION = {
  formatVersion: 8,
  vaultId: 10,
  requiresKeyFile: 26,
  protectionLevel: 27,
  protectionId: 31,
  protectionNumber: 47,
  replacedProtectionNumber: 51,
  keySalt: 55,
  keyPasses: 71,
  keyCheck: 75,
  nonce: 107,
  previousFileIdCount: 131,
  previousFileIds: 133,
} as const;

/** A header and how many bytes it takes, with the signature. */
export interface ReadHeader {
  readonly header: VaultHeader;
  readonly size: number;
}

export function hasSignature(copy: Uint8Array): boolean {
  return SIGNATURE.every((byte, index) => copy[index] === byte);
}

export function isNewerVersion(copy: Uint8Array): boolean {
  return readVersion(copy) > CURRENT_VERSION;
}

export function writeHeader(header: VaultHeader): Uint8Array {
  const ids = header.previousFileIds.map((id) => new TextEncoder().encode(id));
  const size = ids.reduce<number>(
    (sum, id) => sum + ID_LENGTH_SIZE + id.length,
    POSITION.previousFileIds,
  );
  const bytes = new Uint8Array(size);
  const view = viewOf(bytes);
  bytes.set(SIGNATURE);
  view.setUint16(POSITION.formatVersion, CURRENT_VERSION);
  bytes.set(uuidToBytes(header.vaultId), POSITION.vaultId);
  view.setUint8(POSITION.requiresKeyFile, header.requiresKeyFile ? 1 : 0);
  view.setUint32(POSITION.protectionLevel, header.protectionLevel);
  bytes.set(uuidToBytes(header.protectionId), POSITION.protectionId);
  view.setUint32(POSITION.protectionNumber, header.protectionNumber);
  view.setUint32(POSITION.replacedProtectionNumber, header.replacedProtectionNumber);
  bytes.set(header.keySalt, POSITION.keySalt);
  view.setUint32(POSITION.keyPasses, header.keyPasses);
  bytes.set(header.keyCheck, POSITION.keyCheck);
  bytes.set(header.nonce, POSITION.nonce);
  view.setUint16(POSITION.previousFileIdCount, asUnsignedShort(ids.length));
  let position: number = POSITION.previousFileIds;
  for (const id of ids) {
    view.setUint16(position, asUnsignedShort(id.length));
    bytes.set(id, position + ID_LENGTH_SIZE);
    position += ID_LENGTH_SIZE + id.length;
  }
  return bytes;
}

/**
 * Reads the header, or answers null if a value is outside the table of FORMAT.md.
 *
 * @param end where the encrypted content ends: the header cannot go beyond it.
 */
export function readHeader(copy: Uint8Array, end: number): ReadHeader | null {
  const view = viewOf(copy);
  const vaultId = bytesToUuid(copy, POSITION.vaultId);
  const requiresKeyFile = view.getUint8(POSITION.requiresKeyFile);
  const protectionLevel = view.getUint32(POSITION.protectionLevel);
  const protectionId = bytesToUuid(copy, POSITION.protectionId);
  const protectionNumber = view.getUint32(POSITION.protectionNumber);
  const keyPasses = view.getUint32(POSITION.keyPasses);
  const areValid =
    readVersion(copy) === CURRENT_VERSION &&
    RANDOM_UUID.test(vaultId) &&
    RANDOM_UUID.test(protectionId) &&
    requiresKeyFile <= 1 &&
    protectionLevel > 0 &&
    protectionNumber > 0 &&
    keyPasses >= MIN_KEY_PASSES &&
    keyPasses <= MAX_KEY_PASSES;
  if (!areValid) return null;
  const previous = readPreviousFileIds(copy, end);
  if (!previous) return null;
  return {
    size: previous.end,
    header: {
      vaultId,
      requiresKeyFile: requiresKeyFile === 1,
      protectionLevel,
      protectionId,
      protectionNumber,
      replacedProtectionNumber: view.getUint32(POSITION.replacedProtectionNumber),
      keySalt: sliceAt(copy, POSITION.keySalt, SALT_SIZE),
      keyPasses,
      keyCheck: sliceAt(copy, POSITION.keyCheck, KEY_CHECK_SIZE),
      nonce: sliceAt(copy, POSITION.nonce, NONCE_SIZE),
      previousFileIds: previous.ids,
    },
  };
}

function readVersion(copy: Uint8Array): number {
  return viewOf(copy).getUint16(POSITION.formatVersion);
}

function readPreviousFileIds(copy: Uint8Array, end: number): { ids: string[]; end: number } | null {
  const view = viewOf(copy);
  const count = view.getUint16(POSITION.previousFileIdCount);
  const ids: string[] = [];
  let position: number = POSITION.previousFileIds;
  while (ids.length < count) {
    if (end - position < ID_LENGTH_SIZE) return null;
    const length = view.getUint16(position);
    position += ID_LENGTH_SIZE;
    if (end - position < length) return null;
    const id = readText(sliceAt(copy, position, length));
    if (id === null) return null;
    ids.push(id);
    position += length;
  }
  return { ids, end: position };
}

function readText(bytes: Uint8Array): string | null {
  try {
    return new TextDecoder('utf-8', { fatal: true, ignoreBOM: true }).decode(bytes);
  } catch {
    return null;
  }
}

function viewOf(bytes: Uint8Array): DataView {
  return new DataView(bytes.buffer, bytes.byteOffset, bytes.byteLength);
}

function sliceAt(bytes: Uint8Array, position: number, size: number): Uint8Array {
  return bytes.slice(position, position + size);
}

function asUnsignedShort(value: number): number {
  if (value > MAX_UNSIGNED_SHORT) throw new RangeError('It does not fit in the header');
  return value;
}

function uuidToBytes(uuid: string): Uint8Array {
  const digits = uuid.replaceAll('-', '');
  return Uint8Array.from({ length: UUID_SIZE }, (_, index) =>
    parseInt(digits.slice(index * 2, index * 2 + 2), 16),
  );
}

function bytesToUuid(bytes: Uint8Array, position: number): string {
  const digits = Array.from(sliceAt(bytes, position, UUID_SIZE), (byte) =>
    byte.toString(16).padStart(2, '0'),
  ).join('');
  return digits.replace(/^(.{8})(.{4})(.{4})(.{4})(.{12})$/, '$1-$2-$3-$4-$5');
}
