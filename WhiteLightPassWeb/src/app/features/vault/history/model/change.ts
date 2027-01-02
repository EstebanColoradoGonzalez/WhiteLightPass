import { ChangeType } from './change-type';
import { Field } from './field';

/** What a change says. The UUID are texts in lowercase. */
export interface ChangeData {
  readonly id: string;
  readonly type: ChangeType;
  readonly credentialId: string | null;
  readonly groupId: string | null;
  readonly timestamp: number;
  readonly previousChangeIds: readonly string[];
  readonly values: readonly FieldValue[];
  readonly erasedValues: readonly ErasedValue[];
}

/** Something that happened to a credential or a group. Holds secrets (EST-30). */
export class Change implements ChangeData {
  readonly id: string;
  readonly type: ChangeType;
  readonly credentialId: string | null;
  readonly groupId: string | null;
  readonly timestamp: number;
  readonly previousChangeIds: readonly string[];
  readonly values: readonly FieldValue[];
  readonly erasedValues: readonly ErasedValue[];

  constructor(data: ChangeData) {
    this.id = data.id;
    this.type = data.type;
    this.credentialId = data.credentialId;
    this.groupId = data.groupId;
    this.timestamp = data.timestamp;
    this.previousChangeIds = data.previousChangeIds;
    this.values = data.values;
    this.erasedValues = data.erasedValues;
  }

  toJSON(): string {
    return `Change(${this.id}, ${this.type})`;
  }
}

/** A value set by a change. Holds a secret (EST-30). */
export class FieldValue {
  constructor(
    readonly field: Field,
    readonly content: string,
  ) {}

  toJSON(): string {
    return `FieldValue(${this.field})`;
  }
}

/** A previous value that a change removed for ever. */
export interface ErasedValue {
  readonly changeId: string;
  readonly field: Field;
}
