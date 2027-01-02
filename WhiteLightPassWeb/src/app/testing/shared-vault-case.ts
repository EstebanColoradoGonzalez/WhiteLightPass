import { readFileSync, readdirSync } from 'node:fs';
import { join, resolve } from 'node:path';

// The tests run from the folder of the web project.
const FOLDER = resolve('../shared-test-cases/vault-file');

/** A folder of shared-test-cases/vault-file. FORMAT.md explains its files. */
export interface SharedVaultCase {
  readonly name: string;
  readonly copy: Uint8Array;
  readonly opensWith: string[];
  readonly doesNotOpenWith: string[];
  readonly header: Record<string, unknown>;
  readonly changes: unknown[];
  readonly alterations: Alteration[];
}

export interface Alteration {
  readonly name: string;
  readonly position: number;
  readonly value: string;
  readonly recalculateChecksum: boolean;
  readonly expected: string;
}

export function readSharedVaultCases(): SharedVaultCase[] {
  return readdirSync(FOLDER, { withFileTypes: true })
    .filter((entry) => entry.isDirectory())
    .map(({ name }) => ({
      ...JSON.parse(readFileSync(join(FOLDER, name, 'case.json'), 'utf8')),
      name,
      copy: new Uint8Array(readFileSync(join(FOLDER, name, 'vault.wlp'))),
    }));
}
