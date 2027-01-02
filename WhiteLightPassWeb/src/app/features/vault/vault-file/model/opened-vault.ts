import { History } from '../../history/model/history';
import { VaultKey } from '../service/vault-key';
import { VaultHeader } from './vault-header';

/** A copy that was opened: its header, its key and its changes. Holds secrets (EST-30). */
export class OpenedVault {
  constructor(
    readonly header: VaultHeader,
    readonly key: VaultKey,
    readonly history: History,
  ) {}

  close(): void {
    this.key.close();
  }

  toJSON(): string {
    return `OpenedVault(${this.header.vaultId})`;
  }
}
