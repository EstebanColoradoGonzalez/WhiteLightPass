import { SingleTab } from './single-tab';

const LOCK = 'WhiteLightPass';

/** A browser whose lock is free, or of another tab, and that takes the time it is told to answer. */
class FakeLocks {
  isOfOtherTab = false;
  private grant: (() => void) | null = null;

  request(_: string, { signal }: LockOptions, keep: () => Promise<never>): Promise<never> {
    return new Promise((_, reject) => {
      signal?.addEventListener('abort', () => reject(signal.reason));
      this.grant = () => void keep();
    });
  }

  async query(): Promise<LockManagerSnapshot> {
    return { held: this.isOfOtherTab ? [{ name: LOCK }] : [], pending: [{ name: LOCK }] };
  }

  answer(): void {
    this.grant?.();
  }
}

// US-001 QA-13
describe('SingleTab', () => {
  let locks: FakeLocks;
  let answers: boolean[];

  beforeEach(() => {
    vi.useFakeTimers();
    locks = new FakeLocks();
    vi.stubGlobal('navigator', { locks });
    answers = [];
  });

  afterEach(() => {
    vi.useRealTimers();
    vi.unstubAllGlobals();
  });

  it('given a slow browser without another tab, when it answers late, then this is the only tab', async () => {
    // Given
    acquire();

    // When
    await vi.advanceTimersByTimeAsync(5_000);
    const beforeAnswering = [...answers];
    locks.answer();
    await vi.advanceTimersByTimeAsync(5_000);

    // Then
    expect(beforeAnswering).toEqual([]);
    expect(answers).toEqual([true]);
  });

  it('given another tab, when it keeps the vault, then this is not the only tab', async () => {
    // Given
    locks.isOfOtherTab = true;
    acquire();

    // When
    await vi.advanceTimersByTimeAsync(4_000);

    // Then
    expect(answers).toEqual([false]);
  });

  it('given a tab that is being closed, when a busy browser gives up its vault late, then this is the only tab', async () => {
    // Given
    locks.isOfOtherTab = true;
    acquire();

    // When
    await vi.advanceTimersByTimeAsync(2_000);
    locks.answer();
    await vi.advanceTimersByTimeAsync(4_000);

    // Then
    expect(answers).toEqual([true]);
  });

  function acquire(): void {
    void new SingleTab().acquire().then((answer) => answers.push(answer));
  }
});
