import { TestBed } from '@angular/core/testing';

import { FakeClock } from '../../../../testing/fake-clock';
import { valueOf } from '../../../../testing/results';
import { PASSPHRASE_A } from '../../../../testing/test-vault';
import { Libsodium } from '../../../vault/vault-file/service/libsodium';
import {
  MAX_KEY_PASSES,
  MIN_KEY_PASSES,
  VaultKey,
} from '../../../vault/vault-file/service/vault-key';
import { Clock } from './clock';
import { KeyCalibration, passesFor } from './key-calibration';

const SALT = new Uint8Array(16);

describe('KeyCalibration', () => {
  it.each([
    [60, 3, 40],
    [61, 3, 40],
    [59, 3, 41],
    [5_000, 3, MIN_KEY_PASSES],
    [800, 3, MIN_KEY_PASSES],
    [1, 3, MAX_KEY_PASSES],
    [0, 3, MAX_KEY_PASSES],
    [500, 40, 64],
  ])(
    'given %i ms for %i passes, when choosing the passes, then they are %i',
    (milliseconds, measuredPasses, expected) => {
      // Given, When, Then
      expect(passesFor(milliseconds, measuredPasses)).toBe(expected);
    },
  );

  it('given two measurements, when deriving a new key, then the fastest one decides', async () => {
    // Given, When
    const { passes } = await derive(new FakeClock(1_000, 400, 800));

    // Then
    expect(passes).toBe(6);
  });

  it('given a key that was too fast, when deriving it, then the passes increase until it is slow enough', async () => {
    // Given
    const clock = new FakeClock(800, 800, 400, 599, 600);

    // When
    const { passes } = await derive(clock);

    // Then: 3 passes, then 6, then 9.
    expect(passes).toBe(9);
    expect(clock.measurementCount).toBe(5);
  });

  it('given a key that is always too fast, when deriving it, then it stops after five attempts', async () => {
    // Given
    const clock = new FakeClock(800, 800, ...Array<number>(10).fill(590));

    // When
    await derive(clock);

    // Then
    expect(clock.measurementCount).toBe(2 + 5);
  });

  it('given a calibrated key, when deriving it again with its passes, then it is the same', async () => {
    // Given
    const { key, passes } = await derive(new FakeClock(400, 400, 800));

    // When
    const again = VaultKey.derive(TestBed.inject(Libsodium), PASSPHRASE_A, SALT, passes);

    // Then
    expect(valueOf(again).keyCheck).toEqual(key.keyCheck);
  });
});

async function derive(clock: Clock) {
  TestBed.configureTestingModule({ providers: [{ provide: Clock, useValue: clock }] });
  await TestBed.inject(Libsodium).ready;
  return valueOf(TestBed.inject(KeyCalibration).deriveNewKey(PASSPHRASE_A, SALT));
}
