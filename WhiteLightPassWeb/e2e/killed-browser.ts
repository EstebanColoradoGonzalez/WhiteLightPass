import { execFile, execFileSync, spawn } from 'node:child_process';
import {
  existsSync,
  mkdirSync,
  mkdtempSync,
  readFileSync,
  readdirSync,
  rmSync,
  rmdirSync,
} from 'node:fs';
import { join, resolve } from 'node:path';
import { promisify } from 'node:util';

import { BrowserContext, Page, test as base, expect } from '@playwright/test';

import { findWord } from './stored-files';
import { ALREADY_OPEN, PASSPHRASE_A, PASSPHRASE_B, VaultPage } from './vault-page';

// Real browsers over a profile of their own that stays on the disk. Only scripts/web/recorrer.ps1 runs them.

const PROFILES = resolve('tmp/perfiles');
const TURN = join(PROFILES, 'turno');
const EDGE = join(process.env['ProgramFiles(x86)'] ?? '', 'Microsoft/Edge/Application/msedge.exe');
const OTHER_WINDOW = resolve('../scripts/web/OtherWindow.ps1');
// Between the first write of the save and the end of the browser.
const KILL_DELAYS_MILLISECONDS = [0, 5, 15, 40, 100];

interface RealBrowser {
  readonly profile: string;
  open(): Promise<BrowserContext>;
  /** In sight, and knowing if it is in front: Playwright makes every page believe that it is. */
  openInSight(): Promise<VisibleBrowser>;
  kill(): void;
}

interface VisibleBrowser {
  connect(): Promise<BrowserContext>;
  disconnect(context: BrowserContext): Promise<void>;
}

const test = base.extend<{ browserOnDisk: RealBrowser }>({
  browserOnDisk: async ({ playwright, browserName, channel, baseURL, locale }, use) => {
    mkdirSync(PROFILES, { recursive: true });
    const profile = mkdtempSync(join(PROFILES, `${browserName}-`));
    const opened: BrowserContext[] = [];
    let processIds: number[] = [];
    let hasTurn = false;

    const kill = () => {
      for (const id of processIds) {
        try {
          process.kill(id, 'SIGKILL');
        } catch {
          // It ended with the one before.
        }
      }
    };

    await use({
      profile,
      async open() {
        const context = await playwright[browserName].launchPersistentContext(profile, {
          channel,
          baseURL,
          locale,
        });
        opened.push(context);
        processIds = findProcesses(profile);
        return context;
      },
      async openInSight() {
        // One at a time: the windows would cover each other.
        await expect.poll(takeTurn, { timeout: 90_000 }).toBe(true);
        hasTurn = true;
        if (browserName === 'firefox') {
          const context = await playwright.firefox.launchPersistentContext(profile, {
            baseURL,
            locale,
            headless: false,
          });
          opened.push(context);
          return { connect: async () => context, disconnect: async () => undefined };
        }

        // Chromium only stops pretending when Playwright is not connected.
        const program = channel === 'msedge' ? EDGE : playwright.chromium.executablePath();
        const silent = [
          '--no-first-run',
          '--no-default-browser-check',
          '--remote-debugging-port=0',
          // The experiments of the Chromium for tests leave the first page without loading.
          '--disable-field-trial-config',
        ];
        spawn(program, [`--user-data-dir=${profile}`, ...silent, String(baseURL)], {
          stdio: 'ignore',
        });
        const portFile = join(profile, 'DevToolsActivePort');
        await expect.poll(() => existsSync(portFile)).toBe(true);
        processIds = findProcesses(profile);
        const [port] = readFileSync(portFile, 'utf8').split('\n');
        const address = `http://127.0.0.1:${port}`;
        // Connecting while the page is still loading may leave the browser stuck.
        await expect.poll(() => listPages(address)).toContain(`${baseURL}/welcome`);
        return {
          disconnect: async (context) => context.browser()?.close(),
          async connect() {
            const browser = await playwright.chromium.connectOverCDP(address);
            return browser.contexts()[0];
          },
        };
      },
      kill,
    });

    for (const context of opened) await context.close().catch(() => undefined);
    kill();
    if (hasTurn) rmdirSync(TURN);
    rmSync(profile, { recursive: true, force: true, maxRetries: 20, retryDelay: 250 });
  },
});

// US-001 QA-06
test('US-001 QA-06 given an open vault, when another application goes to the front, then it stays open', async ({
  browserOnDisk,
  browserName,
  baseURL,
}) => {
  test.setTimeout(150_000);
  // Given
  const browser = await browserOnDisk.openInSight();
  const context = await browser.connect();
  // Edge also has pages that are not in sight.
  if (browserName === 'firefox') await context.pages()[0].goto('/');
  const vault = new VaultPage(await findPage(context, String(baseURL)));
  await vault.create();
  await vault.page.evaluate(() => {
    const show = () => (document.title = document.visibilityState);
    show();
    addEventListener('visibilitychange', show);
  });
  await browser.disconnect(context);

  // When: the script fails if the page does not notice it, except in Firefox.
  const script = ['-NoProfile', '-File', OTHER_WINDOW, '-ProfileFolder', browserOnDisk.profile];
  if (browserName === 'firefox') script.push('-IsAlwaysInSight');
  await promisify(execFile)('pwsh', script);

  // Then
  const after = new VaultPage(await findPage(await browser.connect(), String(baseURL)));
  if (browserName !== 'firefox') await expect(after.page).toHaveTitle('visible');
  await expect(after.emptyList).toBeVisible();
  await expect(after.page).toHaveURL(/\/credentials$/);
});

// US-001 QA-16
test('US-001 QA-16 given a used vault, when searching the files of the browser, then no passphrase is there', async ({
  browserOnDisk,
}) => {
  // Given
  const context = await browserOnDisk.open();
  const vault = new VaultPage(context.pages()[0]);
  await vault.open();
  await vault.create();
  await vault.page.reload();
  await vault.unlock(PASSPHRASE_B);
  await expect(vault.page.getByRole('alert')).toBeVisible();
  await vault.unlock(PASSPHRASE_A);
  await expect(vault.emptyList).toBeVisible();
  await context.close();

  // When
  const files = readdirSync(browserOnDisk.profile, { recursive: true, withFileTypes: true })
    .filter((entry) => entry.isFile())
    .map((entry) => join(entry.parentPath, entry.name))
    .map((place) => ({ place, content: readFileSync(place).toString('latin1') }));

  // Then: if the search did not find what is there, not finding the phrases would prove nothing.
  expect(findWord('WLPVAULT', files)).not.toEqual([]);
  expect([PASSPHRASE_A, PASSPHRASE_B].flatMap((phrase) => findWord(phrase, files))).toEqual([]);
});

for (const delay of KILL_DELAYS_MILLISECONDS) {
  // US-001 QA-19
  test(`US-001 QA-19 given a save, when killing the browser after ${delay} ms, then there is a whole vault or none`, async ({
    browserOnDisk,
  }) => {
    // Given
    const context = await browserOnDisk.open();
    const first = new VaultPage(context.pages()[0]);
    const killed = new Promise<void>((done) => {
      void first.page.exposeFunction('wlpSaving', () =>
        setTimeout(() => {
          browserOnDisk.kill();
          done();
        }, delay),
      );
    });
    await first.page.addInitScript(() => {
      const put = IDBObjectStore.prototype.put;
      IDBObjectStore.prototype.put = function (value: unknown, name?: IDBValidKey) {
        if (name === 'device') (window as unknown as { wlpSaving: () => void }).wlpSaving();
        return put.call(this, value, name);
      };
    });
    await first.open();
    await first.askToCreate(PASSPHRASE_A);

    // When
    const closed = context.waitForEvent('close');
    await first
      .button('Aceptar')
      .click()
      .catch(() => undefined);
    await killed;
    await closed;

    // Then
    await expectWholeVaultOrNone(await browserOnDisk.open());
  });
}

// US-001 QA-19
test('US-001 QA-19 given a created vault, when killing the browser, then the vault is there', async ({
  browserOnDisk,
}) => {
  // Given
  const context = await browserOnDisk.open();
  const first = new VaultPage(context.pages()[0]);
  await first.open();
  await first.create();

  // When
  const closed = context.waitForEvent('close');
  browserOnDisk.kill();
  await closed;

  // Then
  expect(await expectWholeVaultOrNone(await browserOnDisk.open())).toBe(true);
});

async function expectWholeVaultOrNone(context: BrowserContext): Promise<boolean> {
  const vault = new VaultPage(await openOnlyTab(context));
  // The address is open before the screen is drawn.
  await expect(vault.unlocking.or(vault.welcome)).toBeVisible();
  const hasVault = await vault.unlocking.isVisible();
  test.info().annotations.push({ type: 'vault', description: hasVault ? 'whole' : 'none' });
  if (hasVault) {
    await vault.unlock();
    await expect(vault.emptyList).toBeVisible();
  }
  return hasVault;
}

/** The addresses that the browser has open, without connecting to any. */
async function listPages(address: string): Promise<string[]> {
  const targets: { url: string }[] = await (await fetch(`${address}/json/list`)).json();
  return targets.map(({ url }) => url);
}

async function findPage(context: BrowserContext, address: string): Promise<Page> {
  const find = () => context.pages().find((page) => page.url().startsWith(address));
  await expect.poll(() => find() !== undefined).toBe(true);
  return find() as Page;
}

/** Only one test can make the folder, whatever the process it runs in. */
function takeTurn(): boolean {
  try {
    mkdirSync(TURN);
    return true;
  } catch {
    return false;
  }
}

/** After a sudden end, the browser may bring back the tab that it had, and then that one has the vault. */
async function openOnlyTab(context: BrowserContext): Promise<Page> {
  const page = await context.newPage();
  const vault = new VaultPage(page);
  await vault.open();
  const isOther = page.getByText(ALREADY_OPEN, { exact: true });
  await expect(vault.unlocking.or(vault.welcome).or(isOther)).toBeVisible();
  if (!(await isOther.isVisible())) return page;
  const restored = context
    .pages()
    .filter((other) => other !== page && other.url() !== 'about:blank');
  expect(restored).toHaveLength(1);
  // It may come back in the creation, where there is no vault either.
  await new VaultPage(restored[0]).open();
  return restored[0];
}

/** Only the ones that this test started: nobody else uses that profile. */
function findProcesses(profile: string): number[] {
  const command =
    "Get-CimInstance Win32_Process -Filter \"Name='chrome.exe' or Name='msedge.exe' or Name='firefox.exe'\" | " +
    'ForEach-Object { "$($_.ProcessId) $($_.ParentProcessId) $($_.CommandLine)" }';
  const rows = execFileSync('pwsh', ['-NoProfile', '-Command', command], { encoding: 'utf8' })
    .split(/\r?\n/)
    .map((row) => /^(\d+) (\d+) (.*)$/.exec(row))
    .filter((row) => row !== null)
    .map(([, id, parent, line]) => ({ id: Number(id), parent: Number(parent), line }));
  const own = new Set(rows.filter(({ line }) => line.includes(profile)).map(({ id }) => id));
  for (const { id, parent } of rows) if (own.has(parent)) own.add(id);
  if (own.size === 0) throw new Error(`No browser uses ${profile}`);
  return [...own];
}
