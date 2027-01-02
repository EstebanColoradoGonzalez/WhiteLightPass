import { Injectable } from '@angular/core';

const LOCK = 'WhiteLightPass';
// Enough for a tab that is being closed or reloaded to give it up. Edge, when busy, was seen to take almost a second.
const PATIENCE_MILLISECONDS = 3_000;

/** Lets only one tab of the browser use the vault (CA-10). */
@Injectable({ providedIn: 'root' })
export class SingleTab {
  /** Answers if this is the only tab. The browser keeps it so until the tab is closed. */
  acquire(): Promise<boolean> {
    return new Promise((resolve) => {
      let hasAnswer = false;
      const answer = (isOnly: boolean) => {
        hasAnswer = true;
        resolve(isOnly);
      };
      const keep = () => {
        answer(true);
        return new Promise<never>(() => undefined);
      };
      const giveUp = new AbortController();
      // Without the lock, for any reason, this tab must not touch the vault.
      navigator.locks.request(LOCK, { signal: giveUp.signal }, keep).catch(() => answer(false));

      // A browser that has just started may take longer to answer, and that is not another tab.
      const look = async () => {
        if (hasAnswer) return;
        const { held } = await navigator.locks.query();
        if (held?.some(({ name }) => name === LOCK)) giveUp.abort();
        else setTimeout(look, PATIENCE_MILLISECONDS);
      };
      setTimeout(look, PATIENCE_MILLISECONDS);
    });
  }
}
