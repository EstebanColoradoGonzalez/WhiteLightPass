import { ESLint } from 'eslint';

const IMPORTS = 'no-restricted-imports';
const DYNAMIC_IMPORTS = 'no-restricted-syntax';
const GLOBALS = 'no-restricted-globals';
const PROPERTIES = 'no-restricted-properties';

/** Shows that the lint rejects what the architecture forbids (EST-16 to EST-18, EST-30, EST-31, EST-43, EST-44). */
describe('architecture', () => {
  let eslint: ESLint;

  beforeAll(() => (eslint = new ESLint()));

  it.each([
    // EST-16
    ['shared/a/x.ts', '../../features/access/shared/service/access', IMPORTS],
    ['shared/a/x.ts', '../../core/startup', IMPORTS],
    ['core/a/x.ts', '../../features/vault/storage/service/device-storage', IMPORTS],
    ['app.ts', './features/vault/storage/service/device-storage', IMPORTS],
    ['features/access/shared/service/x.ts', '../../../device/shared/service/device', IMPORTS],
    ['features/access/shared/service/x.ts', '../../../../core/startup', IMPORTS],
    ['features/access/components/a/x.ts', '../../../vault/history/model/history', IMPORTS],
    [
      'features/credentials/credentials/service/x.ts',
      '../../../vault/storage/model/device-data',
      IMPORTS,
    ],
    [
      'features/credentials/delivery/service/x.ts',
      '../../../access/shared/service/access',
      IMPORTS,
    ],
    [
      'features/device/shared/service/x.ts',
      '../../../vault/vault-file/service/vault-file',
      IMPORTS,
    ],
    ['features/vault/history/model/x.ts', '../../storage/model/device-data', IMPORTS],
    ['features/vault/vault-file/service/x.ts', '../../storage/model/device-data', IMPORTS],
    ['features/vault/storage/service/x.ts', '../../history/model/history', IMPORTS],
    ['features/vault/storage/service/x.ts', '../../../access/shared/service/access', IMPORTS],
    // EST-43
    ['core/a/x.ts', '../../features/access/components/welcome/welcome', IMPORTS],
    ['features/access/shared/service/x.ts', '../../components/welcome/welcome', IMPORTS],
    [
      'features/credentials/components/a/x.ts',
      '../../../access/components/welcome/welcome',
      IMPORTS,
    ],
    // EST-17
    ['features/vault/storage/service/x.ts', '@angular/common/http', IMPORTS],
    // EST-31
    ['features/access/shared/service/x.ts', 'libsodium-wrappers-sumo', IMPORTS],
  ])('given %s, when it imports %s, then the lint rejects it', async (file, imported, rule) => {
    // Given, When, Then
    expect(await rulesBrokenBy(file, `export * from '${imported}';`)).toEqual([rule]);
    expect(await rulesBrokenBy(file, `export const x = import('${imported}');`)).toEqual([
      DYNAMIC_IMPORTS,
    ]);
  });

  it.each([
    // EST-17
    ['features/access/shared/service/x.ts', "fetch('/')", GLOBALS],
    ['features/access/shared/service/x.ts', "window.fetch('/')", GLOBALS],
    ['features/access/shared/service/x.ts', 'indexedDB', GLOBALS],
    ['features/access/components/a/x.ts', 'localStorage', GLOBALS],
    ['features/access/components/a/x.ts', 'document.cookie', PROPERTIES],
    ['features/access/components/a/x.ts', 'navigator.clipboard', PROPERTIES],
    // EST-18
    ['features/vault/history/model/x.ts', 'Date.now()', GLOBALS],
    ['features/vault/vault-file/service/x.ts', 'performance.now()', GLOBALS],
    // EST-31
    ['features/access/shared/service/x.ts', 'crypto.subtle', PROPERTIES],
    // EST-44
    ['features/passwords/shared/service/x.ts', 'Math.random()', PROPERTIES],
    // EST-30
    ['features/access/shared/service/x.ts', "console.log('')", 'no-console'],
  ])('given %s, when it uses %s, then the lint rejects it', async (file, used, rule) => {
    // Given, When, Then
    expect(await rulesBrokenBy(file, `export const x = ${used};`)).toEqual([rule]);
  });

  it.each([
    ['app.config.ts', "export * from './features/vault/storage/service/device-storage';"],
    ['core/a/x.ts', "export * from '../../features/access/shared/service/access';"],
    [
      'features/access/shared/service/x.ts',
      "export * from '../../../vault/history/model/history';",
    ],
    ['features/access/components/a/x.ts', "export * from '../../shared/service/access';"],
    ['features/vault/vault-file/service/x.ts', "export * from 'libsodium-wrappers-sumo';"],
    ['features/vault/storage/service/x.ts', 'export const x = indexedDB;'],
  ])('given %s, when it has %s, then the lint allows it', async (file, code) => {
    // Given, When, Then
    expect(await rulesBrokenBy(file, code)).toEqual([]);
  });

  async function rulesBrokenBy(file: string, code: string): Promise<(string | null)[]> {
    const [result] = await eslint.lintText(`${code}\n`, { filePath: `src/app/${file}` });
    return result.messages.map(({ ruleId }) => ruleId);
  }
});
