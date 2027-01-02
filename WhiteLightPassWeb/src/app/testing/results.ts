import { ContractError, Result } from '../shared/result/result';

/** The value of a result that must have worked. */
export function valueOf<T>(result: Result<T>): T {
  if (!result.isSuccess) throw new Error(`It failed: ${result.error.fullMessage}`);
  return result.value;
}

/** The error of a result, or null if it worked. */
export function errorOf(result: Result<unknown>): ContractError | null {
  return result.isSuccess ? null : result.error;
}
