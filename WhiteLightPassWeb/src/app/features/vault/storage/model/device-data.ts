import { AccessState } from '../../../../shared/state/access-state';
import { ConnectionState } from '../../../../shared/state/connection-state';

/** Dispositivo of the domain model, without the cloud access, which only lives in memory (ADR-009). */
export interface DeviceData {
  readonly accessState: AccessState;
  readonly connectionState: ConnectionState;
  readonly lockMinutes: number;
  readonly clearSeconds: number;
  readonly hasClipboardToClear: boolean;
  readonly confirmedProtectionId: string | null;
  readonly confirmedProtectionNumber: number | null;
  readonly unadoptedProtectionNumber: number | null;
  readonly pendingChangeIds: readonly string[];
}

/** What a device has before it is used for the first time (domain model, 6.1). */
export const INITIAL_DEVICE_DATA: DeviceData = {
  accessState: 'NO_VAULT',
  connectionState: 'DISCONNECTED',
  lockMinutes: 5,
  clearSeconds: 20,
  hasClipboardToClear: false,
  confirmedProtectionId: null,
  confirmedProtectionNumber: null,
  unadoptedProtectionNumber: null,
  pendingChangeIds: [],
};
