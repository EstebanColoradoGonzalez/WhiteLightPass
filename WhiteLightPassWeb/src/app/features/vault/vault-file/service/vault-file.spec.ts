import { TestBed } from '@angular/core/testing';

import { ErrorCode } from '../../../../shared/result/error-code';
import { ERROR_DETAILS } from '../../../../shared/result/error-messages';
import { success } from '../../../../shared/result/result';
import { errorOf, valueOf } from '../../../../testing/results';
import {
  PASSPHRASE_A,
  PASSPHRASE_A_WITH_SEPARATE_ACCENT,
  alter,
  testCopy,
  testHeader,
  testKey,
} from '../../../../testing/test-vault';
import { Change, FieldValue } from '../../history/model/change';
import { History } from '../../history/model/history';
import { OpenedVault } from '../model/opened-vault';
import { readContent } from './content-format';
import { Libsodium } from './libsodium';
import { VaultFile } from './vault-file';
import { MAX_KEY_PASSES, MIN_KEY_PASSES, VaultKey } from './vault-key';

const ONE_MEBIBYTE = 1_048_576;
const CHANGE_ID = '3f0c2a51-7c1e-4d6b-9a37-5b1d2e8f4c60';
const VALID_CHANGE = `{"id":"${CHANGE_ID}","type":"CREATE","credentialId":"${CHANGE_ID}","groupId":null,"timestamp":1,"previousChangeIds":[],"values":[{"field":"TITLE","content":"x"}],"erasedValues":[]}`;

describe('VaultFile', () => {
  let vaultFile: VaultFile;

  beforeEach(async () => {
    vaultFile = TestBed.inject(VaultFile);
    await TestBed.inject(Libsodium).ready;
  });

  // US-001 QA-17
  it.each(['a', PASSPHRASE_A])(
    'given an empty vault with the passphrase "%s", when writing it, then it takes exactly one mebibyte',
    (passphrase) => {
      // Given, When
      const copy = testCopy(passphrase);

      // Then
      expect(copy.length).toBe(ONE_MEBIBYTE);
    },
  );

  // US-001 QA-17
  it.each([
    [0, ONE_MEBIBYTE],
    [1, 2 * ONE_MEBIBYTE],
  ])(
    'given a history at the limit of a step and %i characters more, when writing it, then it only grows if it does not fit',
    (extraCharacters, expectedSize) => {
      // Given
      const fixedSize = 133 + 48 + `{"changes":[${VALID_CHANGE}],"padding":""}`.length - 1;
      const history = historyWith('x'.repeat(ONE_MEBIBYTE - fixedSize + extraCharacters));

      // When
      const copy = testCopy(PASSPHRASE_A, history);

      // Then
      expect(copy.length).toBe(expectedSize);
      const read = valueOf(vaultFile.open(copy, PASSPHRASE_A)).history.changes[0].values[0].content;
      expect(read === history.changes[0].values[0].content).toBe(true);
    },
  );

  // US-001 QA-14
  it.each([
    [PASSPHRASE_A, PASSPHRASE_A_WITH_SEPARATE_ACCENT],
    [PASSPHRASE_A_WITH_SEPARATE_ACCENT, PASSPHRASE_A],
  ])(
    'given a copy of "%s", when the accent is written in another way, then it opens',
    (creates, opens) => {
      // Given
      const copy = testCopy(creates);

      // When
      const result = vaultFile.open(copy, opens);

      // Then
      expect(result.isSuccess).toBe(true);
    },
  );

  it.each([
    ['a\uD83Db', 'a\uFFFDb'],
    ['\uDC0E', '\uFFFD'],
    ['a\uD83D', 'a\uFFFD'],
  ])(
    'given a passphrase with half a character, when deriving the key, then it counts as U+FFFD',
    (broken, replaced) => {
      // Given, When
      const { keyCheck } = testKey(broken);

      // Then
      expect(keyCheck).toEqual(testKey(replaced).keyCheck);
    },
  );

  it('given a device without memory, when opening a copy, then it says so', () => {
    // Given
    const copy = testCopy();
    vi.spyOn(TestBed.inject(Libsodium), 'argon2id').mockReturnValue(null);

    // When
    const result = vaultFile.open(copy, PASSPHRASE_A);

    // Then
    expect(errorOf(result)?.code).toBe(ErrorCode.StateNotAllowed);
    expect(errorOf(result)?.details).toEqual([ERROR_DETAILS.notEnoughMemory]);
  });

  it.each([MIN_KEY_PASSES, MAX_KEY_PASSES])(
    'given a header with %i passes, when inspecting it, then it is valid',
    (keyPasses) => {
      // Given
      const key = testKey();
      const copy = vaultFile.write(testHeader(key, keyPasses), key, History.EMPTY);

      // When
      const result = vaultFile.inspect(copy);

      // Then
      expect(valueOf(result).keyPasses).toBe(keyPasses);
    },
  );

  it.each([0, 100, ONE_MEBIBYTE - 1, ONE_MEBIBYTE + 1, 3 * ONE_MEBIBYTE, ONE_MEBIBYTE / 2])(
    'given a file of %i bytes, when inspecting it, then it is tampered',
    (size) => {
      // Given
      const copy = new Uint8Array(size);
      copy.set(testCopy().subarray(0, size));

      // When
      const result = vaultFile.inspect(copy);

      // Then
      expect(errorOf(result)?.code).toBe(ErrorCode.TamperedCopy);
    },
  );

  it('given previous files that do not fit in the copy, when inspecting it, then it is tampered', () => {
    // Given: 65,535 files of 65,535 bytes each.
    const altered = alter(testCopy(), 131, [255, 255, 255, 255], true);

    // When
    const result = vaultFile.inspect(altered);

    // Then
    expect(errorOf(result)?.code).toBe(ErrorCode.TamperedCopy);
  });

  it('given a closed key, when using it, then it does not encrypt with an erased one', () => {
    // Given
    const key = testKey();
    key.close();

    // When, Then
    expect(() => vaultFile.write(testHeader(key), key, History.EMPTY)).toThrow();
  });

  it.each([
    '{"changes":[],"padding":"01"}',
    '{"changes":[],"padding":0}',
    '{"changes":[]}',
    '{"changes":[],"padding":"","other":1}',
    '{"changes":[],"changes":[],"padding":""}',
    '{"changes":null,"padding":""}',
    '{"changes":[],"padding":""}x',
    '\uFEFF{"changes":[],"padding":""}',
    '[]',
    'null',
    '{"changes":[',
    '',
  ])('given the content %s, when reading it, then it is rejected', (content) => {
    // Given, When, Then
    expect(readContent(new TextEncoder().encode(content))).toBeNull();
  });

  it('given bytes that are not UTF-8, when reading them, then they are rejected', () => {
    // Given, When, Then
    expect(readContent(new Uint8Array([0xff, 0xfe]))).toBeNull();
  });

  it.each([
    ['"type":"CREATE"', '"type":"create"'],
    ['"type":"CREATE"', '"kind":"CREATE"'],
    ['"type":"CREATE"', '"type":"CREATE","type":"CREATE"'],
    ['"type":"CREATE"', '"type":"CREATE","\\u0074ype":"CREATE"'],
    ['"field":"TITLE"', '"field":"Title"'],
    ['"content":"x"', '"content":null'],
    ['"content":"x"', '"content":1'],
    ['"timestamp":1', '"timestamp":"1"'],
    ['"timestamp":1', '"timestamp":1.5'],
    ['"timestamp":1', '"timestamp":1.0'],
    ['"timestamp":1', '"timestamp":1e3'],
    ['"groupId":null,', ''],
    ['"groupId":null', '"groupId":""'],
    ['"id":"3f0c', '"id":"3F0C'],
  ])('given a change with %s as %s, when reading it, then it is rejected', (valid, broken) => {
    // Given
    const json = `{"changes":[${VALID_CHANGE}],"padding":"00"}`;
    const changed = json.replace(valid, broken);

    // When
    const history = readContent(new TextEncoder().encode(changed));

    // Then
    expect(changed).not.toBe(json);
    expect(history).toBeNull();
  });

  it.each(['a:b', '1.5e3', '"', '\\', '\\"', '\\\\":"', 'é\n\t🐎', '{"a":1}'])(
    'given the value %j, when writing and reading it, then it is the same',
    (content) => {
      // Given
      const copy = testCopy(PASSPHRASE_A, historyWith(content));

      // When
      const { history } = valueOf(vaultFile.open(copy, PASSPHRASE_A));

      // Then
      expect(history.changes[0].values[0].content).toBe(content);
    },
  );

  // EST-30
  it('given types that hold secrets, when they become text, then the secret is not shown', () => {
    // Given
    const secret = 'secreto-inventado';
    const history = historyWith(secret);
    const key: VaultKey = testKey();
    const vault = new OpenedVault(testHeader(key), key, history);
    const [change] = history.changes;
    const holders = [history, change, change.values[0], key, vault, success(history)];

    // When
    const text = holders.map((holder) => `${holder} ${JSON.stringify(holder)}`).join('\n');

    // Then
    expect(text).not.toContain(secret);
  });
});

function historyWith(title: string): History {
  return new History([
    new Change({
      id: CHANGE_ID,
      type: 'CREATE',
      credentialId: CHANGE_ID,
      groupId: null,
      timestamp: 1,
      previousChangeIds: [],
      values: [new FieldValue('TITLE', title)],
      erasedValues: [],
    }),
  ]);
}
