import { AccessState } from '../../../../shared/state/access-state';
import { ConnectionState } from '../../../../shared/state/connection-state';

/** The answer of INT-01. */
export interface DeviceStatus {
  /** If there is a vault and if it is open. */
  readonly accessState: AccessState;
  /** How the connection with the cloud is. */
  readonly connectionState: ConnectionState;
  /** Null without a vault or with a tampered copy. Until US-013, never true. */
  readonly requiresKeyFile: boolean | null;
  /** Another device changed what opens the vault. */
  readonly hasUnlockChanged: boolean;
  /** Changes that did not reach the cloud yet. */
  readonly pendingChangeCount: number;
  /** A copied value is still to be cleared. */
  readonly hasClipboardToClear: boolean;
}
