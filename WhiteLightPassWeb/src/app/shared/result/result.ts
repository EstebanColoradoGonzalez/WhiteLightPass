import { ErrorCode } from './error-code';
import { ERROR_MESSAGES } from './error-messages';

/** The outcome of an operation that can fail: its output, or an error of the contract. */
export type Result<T> = Success<T> | Failure;

export interface Success<T> {
  readonly isSuccess: true;
  readonly value: T;
}

export interface Failure {
  readonly isSuccess: false;
  readonly error: ContractError;
}

/** An error of the contract (4.1). Never includes a secret. */
export class ContractError {
  constructor(
    readonly code: ErrorCode,
    readonly details: readonly string[] = [],
  ) {}

  /** The message followed by its details, for the errors that are shown whole. */
  get fullMessage(): string {
    return [ERROR_MESSAGES[this.code], ...this.details].join(' ');
  }
}

export function success<T>(value: T): Success<T> {
  return { isSuccess: true, value };
}

export function failure(code: ErrorCode, ...details: string[]): Failure {
  return { isSuccess: false, error: new ContractError(code, details) };
}
