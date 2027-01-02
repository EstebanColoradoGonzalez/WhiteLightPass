import { Page } from '@playwright/test';

/** The moments of the save of a new vault in which everything can end (QA-19). */
export const SAVE_MOMENTS = [
  { moment: 'antes de guardar', key: 'device', isBefore: true, leaves: 'no vault' },
  { moment: 'tras los datos del dispositivo', key: 'device', isBefore: false, leaves: 'no vault' },
  { moment: 'con la copia a medio guardar', key: 'vault', isBefore: true, leaves: 'either' },
  { moment: 'tras guardar la copia', key: 'vault', isBefore: false, leaves: 'a vault' },
] as const;

export type SaveMoment = (typeof SAVE_MOMENTS)[number];

/**
 * Leaves the application waiting for ever at that moment of the save.
 * Goes before opening the page. What it answers ends when the moment arrives.
 */
export async function stopAt(
  page: Page,
  { key, isBefore }: SaveMoment,
): Promise<() => Promise<void>> {
  let reach: () => void;
  const reached = new Promise<void>((resolve) => (reach = resolve));
  await page.exposeFunction('wlpReached', () => reach());
  await page.addInitScript(
    ({ key, isBefore }) => {
      const notify = (window as unknown as { wlpReached: () => void }).wlpReached;
      const put = IDBObjectStore.prototype.put;
      IDBObjectStore.prototype.put = function (value: unknown, name?: IDBValidKey) {
        if (name !== key) return put.call(this, value, name);
        // It goes before the one of the application, which never knows that it was saved.
        this.transaction.addEventListener('complete', (event) => {
          event.stopImmediatePropagation();
          if (!isBefore) notify();
        });
        if (isBefore) notify();
        // Nothing of the device data is sent: it is the moment before the first write.
        if (isBefore && key === 'device') return this.get(name);
        return put.call(this, value, name);
      };
    },
    { key, isBefore },
  );
  return () => reached;
}
