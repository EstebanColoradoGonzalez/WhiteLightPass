import { Injectable, inject, signal } from '@angular/core';

import { ErrorCode } from '../../../../shared/result/error-code';
import { ERROR_DETAILS } from '../../../../shared/result/error-messages';
import { Failure, Result, failure, success } from '../../../../shared/result/result';
import { AccessState } from '../../../../shared/state/access-state';
import { History } from '../../../vault/history/model/history';
import { DeviceData, INITIAL_DEVICE_DATA } from '../../../vault/storage/model/device-data';
import { DeviceStorage } from '../../../vault/storage/service/device-storage';
import { OpenedVault } from '../../../vault/vault-file/model/opened-vault';
import { FIRST_PROTECTION } from '../../../vault/vault-file/model/vault-header';
import { NONCE_SIZE, SALT_SIZE } from '../../../vault/vault-file/service/header-format';
import { Libsodium } from '../../../vault/vault-file/service/libsodium';
import { VaultFile } from '../../../vault/vault-file/service/vault-file';
import { CalibratedKey, KeyCalibration } from './key-calibration';

/** The warnings that the user accepted before creating. */
export interface CreationAcceptance {
  readonly acceptsNoRecovery: boolean;
  readonly acceptsBrowserRisk: boolean;
}

/** Creates, opens and locks the vault. The only owner of the open vault and of its state (COM-03). */
@Injectable({ providedIn: 'root' })
export class Access {
  private readonly storage = inject(DeviceStorage);
  private readonly vaultFile = inject(VaultFile);
  private readonly calibration = inject(KeyCalibration);
  private readonly libsodium = inject(Libsodium);

  // Until it is known, it offers neither to create another vault nor anything of this one.
  private readonly currentState = signal<AccessState>('LOCKED');
  private openVault: OpenedVault | null = null;
  // The operations that change something wait for each other: the vault is saved whole (blueprint, 6).
  private lastTurn: Promise<unknown> = Promise.resolve();

  readonly state = this.currentState.asReadonly();

  /** Finds out if there is a vault. Goes before anything else. */
  start(): Promise<void> {
    return this.inTurn(async () => {
      await this.libsodium.ready;
      this.currentState.set(await this.readInitialState());
    });
  }

  /** INT-02. Creates the only vault of the device, empty, and leaves it open. */
  create(passphrase: string, acceptance: CreationAcceptance): Promise<Result<AccessState>> {
    return this.inTurn(async () => {
      const rejection = this.rejectionOfCreate(passphrase, acceptance);
      if (rejection) return rejection;
      const salt = randomBytes(SALT_SIZE);
      const calibrated = this.calibration.deriveNewKey(passphrase, salt);
      if (!calibrated.isSuccess) return calibrated;
      const vault = newVault(calibrated.value, salt);
      const saved = await this.saveNewVault(vault);
      if (!saved.isSuccess) {
        vault.close();
        return saved;
      }
      return this.open(vault);
    });
  }

  /** INT-04. Opens the copy of the device. There is no limit of attempts (RF-05). */
  unlock(passphrase: string, acceptsBrowserRisk: boolean): Promise<Result<AccessState>> {
    return this.inTurn(async () => {
      if (this.state() === 'OPEN') return success(this.state());
      const rejection = this.rejectionOfUnlock(passphrase, acceptsBrowserRisk);
      if (rejection) return rejection;
      const copy = await this.storage.readVaultCopy();
      if (!copy.isSuccess) return copy;
      const opened = this.vaultFile.open(copy.value, passphrase);
      if (opened.isSuccess) return this.open(opened.value);
      if (opened.error.code === ErrorCode.TamperedCopy) await this.markAsTampered();
      return opened;
    });
  }

  /** INT-05. Forgets the key and the content of the vault. */
  lock(): Promise<Result<AccessState>> {
    return this.inTurn(async () => {
      if (this.state() === 'OPEN') {
        this.openVault?.close();
        this.openVault = null;
        this.currentState.set('LOCKED');
      }
      return this.state() === 'LOCKED' ? success(this.state()) : failure(ErrorCode.StateNotAllowed);
    });
  }

  private inTurn<T>(operation: () => Promise<T>): Promise<T> {
    const turn = this.lastTurn.then(operation);
    // A defect in one operation reaches whoever asked for it, and does not stop the next ones.
    this.lastTurn = turn.catch(() => undefined);
    return turn;
  }

  // The copy decides, so a sudden end between the two writes leaves nothing half done.
  private async readInitialState(): Promise<AccessState> {
    const hasCopy = await this.storage.hasVaultCopy();
    if (hasCopy.isSuccess && !hasCopy.value) return 'NO_VAULT';
    const data = await this.storage.readDeviceData();
    return data?.accessState === 'TAMPERED_COPY' ? 'TAMPERED_COPY' : 'LOCKED';
  }

  private rejectionOfCreate(passphrase: string, acceptance: CreationAcceptance): Failure | null {
    // RES-02: there is only one vault.
    if (this.state() !== 'NO_VAULT') return failure(ErrorCode.VaultAlreadyExists);
    if (!passphrase) return passphraseMissing();
    const warnings: string[] = [];
    // REG-07: nobody can recover the vault, and the user must know it before creating it.
    if (!acceptance.acceptsNoRecovery) warnings.push(ERROR_DETAILS.noRecoveryWarning);
    if (!acceptance.acceptsBrowserRisk) warnings.push(ERROR_DETAILS.browserWarning);
    return warnings.length > 0 ? failure(ErrorCode.MissingConfirmation, ...warnings) : null;
  }

  private rejectionOfUnlock(passphrase: string, acceptsBrowserRisk: boolean): Failure | null {
    if (this.state() === 'TAMPERED_COPY') return failure(ErrorCode.TamperedCopy);
    if (this.state() !== 'LOCKED') return failure(ErrorCode.StateNotAllowed);
    if (!passphrase) return passphraseMissing();
    // RF-13
    return acceptsBrowserRisk
      ? null
      : failure(ErrorCode.MissingConfirmation, ERROR_DETAILS.browserWarning);
  }

  // The copy goes last: the vault exists from the moment it is saved.
  private async saveNewVault(vault: OpenedVault): Promise<Result<void>> {
    const previous = await this.storage.readDeviceData();
    const savedDevice = await this.storage.writeDeviceData(
      forNewVault(previous ?? INITIAL_DEVICE_DATA),
    );
    if (!savedDevice.isSuccess) return savedDevice;
    const copy = this.vaultFile.write(vault.header, vault.key, vault.history);
    const savedCopy = await this.storage.writeVaultCopy(copy);
    if (!savedCopy.isSuccess) {
      // If this fails too, nothing is lost: without a copy, the state is NO_VAULT anyway.
      if (previous) await this.storage.writeDeviceData(previous);
      else await this.storage.deleteDeviceData();
    }
    return savedCopy;
  }

  private open(vault: OpenedVault): Result<AccessState> {
    this.openVault = vault;
    this.currentState.set('OPEN');
    return success(this.state());
  }

  private async markAsTampered(): Promise<void> {
    // Before showing it, so that reloading right away finds it. If it cannot be saved, the next attempt finds it out again.
    const data = (await this.storage.readDeviceData()) ?? INITIAL_DEVICE_DATA;
    await this.storage.writeDeviceData({ ...data, accessState: 'TAMPERED_COPY' });
    this.currentState.set('TAMPERED_COPY');
  }
}

function newVault({ key, passes }: CalibratedKey, salt: Uint8Array): OpenedVault {
  const header = {
    ...FIRST_PROTECTION,
    vaultId: crypto.randomUUID(),
    protectionId: crypto.randomUUID(),
    keySalt: salt,
    keyPasses: passes,
    keyCheck: key.keyCheck,
    nonce: randomBytes(NONCE_SIZE),
  };
  return new OpenedVault(header, key, History.EMPTY);
}

// What was known of another vault is not valid for this one (domain model, 2.5). The settings stay.
function forNewVault(data: DeviceData): DeviceData {
  return {
    ...data,
    accessState: 'LOCKED',
    confirmedProtectionId: null,
    confirmedProtectionNumber: null,
    unadoptedProtectionNumber: null,
    pendingChangeIds: [],
  };
}

function passphraseMissing(): Failure {
  return failure(ErrorCode.InvalidData, ERROR_DETAILS.passphraseMissing);
}

function randomBytes(size: number): Uint8Array {
  return crypto.getRandomValues(new Uint8Array(size));
}
