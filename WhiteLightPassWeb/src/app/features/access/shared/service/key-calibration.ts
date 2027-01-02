import { Injectable, inject } from '@angular/core';

import { Result, success } from '../../../../shared/result/result';
import { Libsodium } from '../../../vault/vault-file/service/libsodium';
import {
  MAX_KEY_PASSES,
  MIN_KEY_PASSES,
  VaultKey,
} from '../../../vault/vault-file/service/vault-key';
import { Clock } from './clock';

const MEASUREMENT_COUNT = 2;
const MAX_ATTEMPTS = 5;
// RNF-03 asks for 0.5 s. The margin keeps a later check from falling below it.
const TARGET_MILLISECONDS = 800;
const MIN_ACCEPTED_MILLISECONDS = 600;

/** A new key and the passes that it took. */
export interface CalibratedKey {
  readonly key: VaultKey;
  readonly passes: number;
}

/** Chooses how many passes make the key slow enough in this device (RNF-03). */
@Injectable({ providedIn: 'root' })
export class KeyCalibration {
  private readonly clock = inject(Clock);
  private readonly libsodium = inject(Libsodium);

  /** Calculates the key of a new protection, with the passes that this device needs. */
  deriveNewKey(passphrase: string, salt: Uint8Array): Result<CalibratedKey> {
    let fastest = Infinity;
    for (let count = 0; count < MEASUREMENT_COUNT; count++) {
      const { derived, milliseconds } = this.deriveTimed(passphrase, salt, MIN_KEY_PASSES);
      if (!derived.isSuccess) return derived;
      derived.value.close();
      fastest = Math.min(fastest, milliseconds);
    }

    let passes = passesFor(fastest, MIN_KEY_PASSES);
    for (let attempt = 1; ; attempt++) {
      const { derived, milliseconds } = this.deriveTimed(passphrase, salt, passes);
      if (!derived.isSuccess) return derived;
      const isSlowEnough = milliseconds >= MIN_ACCEPTED_MILLISECONDS;
      if (isSlowEnough || attempt === MAX_ATTEMPTS || passes === MAX_KEY_PASSES) {
        return success({ key: derived.value, passes });
      }
      derived.value.close();
      passes = passesFor(milliseconds, passes);
    }
  }

  private deriveTimed(passphrase: string, salt: Uint8Array, passes: number) {
    const start = this.clock.elapsed();
    const derived = VaultKey.derive(this.libsodium, passphrase, salt, passes);
    return { derived, milliseconds: this.clock.elapsed() - start };
  }
}

/** How many passes take the target time, if the measured ones took `milliseconds`. */
export function passesFor(milliseconds: number, measuredPasses: number): number {
  const passes = Math.ceil((measuredPasses * TARGET_MILLISECONDS) / milliseconds);
  return Math.min(Math.max(passes, MIN_KEY_PASSES), MAX_KEY_PASSES);
}
