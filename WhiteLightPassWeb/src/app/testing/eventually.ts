const LIMIT_MILLISECONDS = 15_000;

/** Waits for something that takes the time of a key. Only how often it looks is fixed. */
export function eventually<T>(value: () => T) {
  return expect.poll(value, { timeout: LIMIT_MILLISECONDS });
}
