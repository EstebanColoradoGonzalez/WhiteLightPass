/** What a copy says without the master passphrase. Its bytes are in FORMAT.md. */
export interface VaultHeader {
  readonly vaultId: string;
  readonly requiresKeyFile: boolean;
  readonly protectionLevel: number;
  readonly protectionId: string;
  readonly protectionNumber: number;
  readonly replacedProtectionNumber: number;
  readonly keySalt: Uint8Array;
  readonly keyPasses: number;
  readonly keyCheck: Uint8Array;
  readonly nonce: Uint8Array;
  readonly previousFileIds: readonly string[];
}

/** What a header says until something changes the protection or reaches the cloud. */
export const FIRST_PROTECTION = {
  requiresKeyFile: false,
  protectionLevel: 1,
  protectionNumber: 1,
  replacedProtectionNumber: 0,
  previousFileIds: [],
} as const;
