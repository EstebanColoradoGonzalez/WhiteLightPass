import { ErrorCode } from '../shared/result/error-code';
import { ERROR_DETAILS } from '../shared/result/error-messages';
import { Result, failure, success } from '../shared/result/result';
import { DeviceData } from '../features/vault/storage/model/device-data';
import { DeviceStorage } from '../features/vault/storage/service/device-storage';

/** The storage of the tests. It can be told to fail. */
export class InMemoryDeviceStorage implements DeviceStorage {
  vaultCopy: Uint8Array | null = null;
  deviceData: DeviceData | null = null;
  failsToSaveCopy = false;
  failsToSaveDeviceData = false;
  failsToRead = false;
  copyWriteCount = 0;

  async hasVaultCopy(): Promise<Result<boolean>> {
    return this.failsToRead ? copyNotReadable() : success(this.vaultCopy !== null);
  }

  async readVaultCopy(): Promise<Result<Uint8Array>> {
    return this.failsToRead || !this.vaultCopy
      ? copyNotReadable()
      : success(this.vaultCopy.slice());
  }

  async writeVaultCopy(copy: Uint8Array): Promise<Result<void>> {
    if (this.failsToSaveCopy) return failure(ErrorCode.NotSaved);
    this.vaultCopy = copy.slice();
    this.copyWriteCount++;
    return success(undefined);
  }

  async readDeviceData(): Promise<DeviceData | null> {
    return this.deviceData;
  }

  async writeDeviceData(data: DeviceData): Promise<Result<void>> {
    if (this.failsToSaveDeviceData) return failure(ErrorCode.NotSaved);
    this.deviceData = data;
    return success(undefined);
  }

  async deleteDeviceData(): Promise<Result<void>> {
    this.deviceData = null;
    return success(undefined);
  }
}

function copyNotReadable() {
  return failure(ErrorCode.StateNotAllowed, ERROR_DETAILS.copyNotReadable);
}
