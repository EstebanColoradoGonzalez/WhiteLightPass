import { Result } from '../../../../shared/result/result';
import { DeviceData } from '../model/device-data';

/**
 * What stays in the device: the encrypted copy and the device data (COM-12).
 * Each write is whole or nothing. The tests replace it (ADR-014).
 */
export abstract class DeviceStorage {
  /** Says if there is a copy. Fails if the device does not let it be known. */
  abstract hasVaultCopy(): Promise<Result<boolean>>;

  abstract readVaultCopy(): Promise<Result<Uint8Array>>;

  abstract writeVaultCopy(copy: Uint8Array): Promise<Result<void>>;

  /** Reads the device data, or answers null if there are none or they are not understood. */
  abstract readDeviceData(): Promise<DeviceData | null>;

  abstract writeDeviceData(data: DeviceData): Promise<Result<void>>;

  abstract deleteDeviceData(): Promise<Result<void>>;
}
