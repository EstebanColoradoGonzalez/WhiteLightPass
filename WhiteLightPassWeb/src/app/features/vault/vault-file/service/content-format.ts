import { Change, ErasedValue, FieldValue } from '../../history/model/change';
import { CHANGE_TYPES } from '../../history/model/change-type';
import { FIELDS } from '../../history/model/field';
import { History } from '../../history/model/history';

const PADDING_CHARACTER = '0';
// What follows the padding: its closing quote and the end of the object.
const ENDING_SIZE = '"}'.length;
const UUID = /^[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}$/;

/** Something in the JSON is not what EST-41 says. */
class UnexpectedContent extends Error {}

/** The history as the JSON of FORMAT.md, with an empty padding. */
export function writeContent(history: History): Uint8Array {
  // Name by name and in the order of EST-41: the types do not show their secrets by themselves.
  const changes = history.changes.map((change) => ({
    id: change.id,
    type: change.type,
    credentialId: change.credentialId,
    groupId: change.groupId,
    timestamp: change.timestamp,
    previousChangeIds: change.previousChangeIds,
    values: change.values.map(({ field, content }) => ({ field, content })),
    erasedValues: change.erasedValues.map(({ changeId, field }) => ({ changeId, field })),
  }));
  return new TextEncoder().encode(JSON.stringify({ changes, padding: '' }));
}

/** The same JSON, with the padding that makes it take `size` bytes. */
export function padContent(json: Uint8Array, size: number): Uint8Array {
  const beginning = json.length - ENDING_SIZE;
  const padded = new Uint8Array(size).fill(PADDING_CHARACTER.charCodeAt(0));
  padded.set(json.subarray(0, beginning));
  padded.set(json.subarray(beginning), size - ENDING_SIZE);
  return padded;
}

/** Reads the JSON, or answers null if it does not have exactly the names and values of EST-41. */
export function readContent(bytes: Uint8Array): History | null {
  const json = decode(bytes);
  if (json === null) return null;
  try {
    const content = readMembers(parse(json), ['changes', 'padding']);
    const changes = readList(content['changes'], readChange);
    expectThat(!/[^0]/.test(readString(content['padding'])));
    expectThat(hasNothingRepeated(json, changes));
    return new History(changes);
  } catch (error) {
    if (error instanceof UnexpectedContent) return null;
    throw error;
  }
}

function decode(bytes: Uint8Array): string | null {
  try {
    return new TextDecoder('utf-8', { fatal: true, ignoreBOM: true }).decode(bytes);
  } catch {
    return null;
  }
}

function parse(json: string): unknown {
  try {
    return JSON.parse(json);
  } catch {
    throw new UnexpectedContent();
  }
}

function readChange(value: unknown): Change {
  const change = readMembers(value, [
    'id',
    'type',
    'credentialId',
    'groupId',
    'timestamp',
    'previousChangeIds',
    'values',
    'erasedValues',
  ]);
  return new Change({
    id: readUuid(change['id']),
    type: readOneOf(change['type'], CHANGE_TYPES),
    credentialId: readOptionalUuid(change['credentialId']),
    groupId: readOptionalUuid(change['groupId']),
    timestamp: readWholeNumber(change['timestamp']),
    previousChangeIds: readList(change['previousChangeIds'], readUuid),
    values: readList(change['values'], readFieldValue),
    erasedValues: readList(change['erasedValues'], readErasedValue),
  });
}

function readFieldValue(value: unknown): FieldValue {
  const members = readMembers(value, ['field', 'content']);
  return new FieldValue(readOneOf(members['field'], FIELDS), readString(members['content']));
}

function readErasedValue(value: unknown): ErasedValue {
  const members = readMembers(value, ['changeId', 'field']);
  return { changeId: readUuid(members['changeId']), field: readOneOf(members['field'], FIELDS) };
}

function readMembers(value: unknown, names: readonly string[]): Record<string, unknown> {
  expectThat(typeof value === 'object' && value !== null && !Array.isArray(value));
  const members = value as Record<string, unknown>;
  expectThat(Object.keys(members).length === names.length);
  expectThat(names.every((name) => Object.hasOwn(members, name)));
  return members;
}

function readList<T>(value: unknown, read: (item: unknown) => T): T[] {
  expectThat(Array.isArray(value));
  return (value as unknown[]).map((item) => read(item));
}

function readString(value: unknown): string {
  expectThat(typeof value === 'string');
  return value as string;
}

function readOneOf<T extends string>(value: unknown, names: readonly T[]): T {
  expectThat(names.includes(value as T));
  return value as T;
}

function readUuid(value: unknown): string {
  const text = readString(value);
  expectThat(UUID.test(text));
  return text;
}

function readOptionalUuid(value: unknown): string | null {
  return value === null ? null : readUuid(value);
}

function readWholeNumber(value: unknown): number {
  expectThat(Number.isSafeInteger(value));
  return value as number;
}

function expectThat(condition: boolean): void {
  if (!condition) throw new UnexpectedContent();
}

/**
 * JSON.parse keeps the last one of two equal names, and reads 1.0 as 1. FORMAT.md allows neither.
 * Every name is followed by a colon, so a repeated one leaves more colons than names were read.
 */
function hasNothingRepeated(json: string, changes: readonly Change[]): boolean {
  const names = changes.reduce(
    (sum, change) => sum + 8 + 2 * (change.values.length + change.erasedValues.length),
    2,
  );
  const structure = withoutTexts(json);
  return structure.split(':').length - 1 === names && !/[.eE]/.test(structure);
}

/** What is outside the quotes of a valid JSON. */
function withoutTexts(json: string): string {
  const parts: string[] = [];
  let position = 0;
  for (;;) {
    const start = json.indexOf('"', position);
    if (start < 0) break;
    parts.push(json.slice(position, start));
    let end = json.indexOf('"', start + 1);
    while (isEscaped(json, end)) end = json.indexOf('"', end + 1);
    position = end + 1;
  }
  parts.push(json.slice(position));
  return parts.join('');
}

function isEscaped(json: string, position: number): boolean {
  let first = position;
  while (json[first - 1] === '\\') first--;
  return (position - first) % 2 === 1;
}
