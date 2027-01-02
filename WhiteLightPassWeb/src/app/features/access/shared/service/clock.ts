import { Injectable } from '@angular/core';

/** Measures time. The tests replace it (ADR-014). */
@Injectable({ providedIn: 'root', useFactory: () => new MonotonicClock() })
export abstract class Clock {
  /** Milliseconds since a fixed moment. Only the difference between two answers means something. */
  abstract elapsed(): number;
}

/** The clock of the browser that nobody can change by hand. */
class MonotonicClock extends Clock {
  override elapsed(): number {
    return performance.now();
  }
}
