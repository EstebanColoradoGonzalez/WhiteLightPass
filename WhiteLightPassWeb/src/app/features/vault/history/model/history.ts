import { Change } from './change';

/** Every change of the vault, in memory. Holds secrets (EST-30). */
export class History {
  static readonly EMPTY = new History([]);

  constructor(readonly changes: readonly Change[]) {}

  toJSON(): string {
    return `History(${this.changes.length} changes)`;
  }
}
