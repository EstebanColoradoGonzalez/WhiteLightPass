import { Clock } from '../features/access/shared/service/clock';

const SLOW_DEVICE_MILLISECONDS = 1000;

/** A clock that says how long each measurement took, whatever the real time was. */
export class FakeClock implements Clock {
  measurementCount = 0;
  private readonly pending: number[];
  private now = 0;
  private isMeasuring = false;

  /** What each one takes, in order. Then, one second: a slow device, with few passes. */
  constructor(...measurements: number[]) {
    this.pending = measurements;
  }

  elapsed(): number {
    if (this.isMeasuring) {
      this.now += this.pending.shift() ?? SLOW_DEVICE_MILLISECONDS;
      this.measurementCount++;
    }
    this.isMeasuring = !this.isMeasuring;
    return this.now;
  }
}
