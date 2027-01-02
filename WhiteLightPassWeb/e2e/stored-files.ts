import { Page } from '@playwright/test';

// What the application keeps in IndexedDB, read and written from outside of it.

const PLACE = { database: 'WhiteLightPass', store: 'files', key: 'vault' };

export async function readVaultCopy(page: Page): Promise<Buffer> {
  const text = await page.evaluate(async ({ database, store, key }) => {
    const opened = await new Promise<IDBDatabase>((resolve, reject) => {
      const request = indexedDB.open(database);
      request.onsuccess = () => resolve(request.result);
      request.onerror = () => reject(request.error);
    });
    const copy = await new Promise<Uint8Array<ArrayBuffer>>((resolve, reject) => {
      const request = opened.transaction(store).objectStore(store).get(key);
      request.onsuccess = () => resolve(request.result);
      request.onerror = () => reject(request.error);
    });
    opened.close();
    return new Promise<string>((resolve) => {
      const reader = new FileReader();
      reader.onload = () => resolve(String(reader.result));
      reader.readAsDataURL(new Blob([copy]));
    });
  }, PLACE);
  return Buffer.from(text.slice(text.indexOf(',') + 1), 'base64');
}

export async function writeVaultCopy(page: Page, copy: Buffer): Promise<void> {
  await page.evaluate(
    async ({ database, store, key, content }) => {
      const bytes = Uint8Array.from(atob(content), (character) => character.charCodeAt(0));
      const opened = await new Promise<IDBDatabase>((resolve, reject) => {
        const request = indexedDB.open(database);
        request.onsuccess = () => resolve(request.result);
        request.onerror = () => reject(request.error);
      });
      await new Promise<void>((resolve, reject) => {
        const transaction = opened.transaction(store, 'readwrite');
        transaction.objectStore(store).put(bytes, key);
        transaction.oncomplete = () => resolve();
        transaction.onabort = () => reject(transaction.error);
      });
      opened.close();
    },
    { ...PLACE, content: copy.toString('base64') },
  );
}

/** Everything that the browser keeps for the page, as texts of one character per byte. */
export function readEverythingStored(page: Page): Promise<{ place: string; content: string }[]> {
  return page.evaluate(async () => {
    const found: { place: string; content: string }[] = [];
    const add = async (place: string, value: unknown) => {
      const isBytes = value instanceof Uint8Array || value instanceof ArrayBuffer;
      const bytes = isBytes
        ? new Uint8Array(value as Uint8Array)
        : new TextEncoder().encode(typeof value === 'string' ? value : JSON.stringify(value));
      let content = '';
      for (let start = 0; start < bytes.length; start += 8192)
        content += String.fromCharCode(...bytes.subarray(start, start + 8192));
      found.push({ place, content });
    };

    for (const { name } of await indexedDB.databases()) {
      const database = await new Promise<IDBDatabase>((resolve, reject) => {
        const request = indexedDB.open(name ?? '');
        request.onsuccess = () => resolve(request.result);
        request.onerror = () => reject(request.error);
      });
      for (const store of Array.from(database.objectStoreNames)) {
        const values = await new Promise<unknown[]>((resolve, reject) => {
          const request = database.transaction(store).objectStore(store).getAll();
          request.onsuccess = () => resolve(request.result);
          request.onerror = () => reject(request.error);
        });
        for (const value of values) await add(`IndexedDB ${name}/${store}`, value);
      }
      database.close();
    }
    await add('localStorage', { ...localStorage });
    await add('sessionStorage', { ...sessionStorage });
    await add('cookies', document.cookie);
    for (const name of await caches.keys()) {
      const cache = await caches.open(name);
      for (const request of await cache.keys()) {
        const response = await cache.match(request);
        await add(`caché ${name}`, await response?.arrayBuffer());
      }
    }
    return found;
  });
}

/** Where a word is, in UTF-8 or in UTF-16. */
export function findWord(
  word: string,
  files: readonly { place: string; content: string }[],
): string[] {
  const forms = [
    Buffer.from(word, 'utf8'),
    Buffer.from(word, 'utf16le'),
    Buffer.from(word, 'utf16le').swap16(),
  ].map((bytes) => bytes.toString('latin1'));
  return files
    .filter(({ content }) => forms.some((form) => content.includes(form)))
    .map(({ place }) => `"${word}" en ${place}`);
}
