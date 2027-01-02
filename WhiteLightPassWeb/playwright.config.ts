import { availableParallelism } from 'node:os';

import { defineConfig, devices } from '@playwright/test';

// Not the one of "npm start", which may be running.
const PORT = 4300;
const SPECS = '**/*.spec.ts';

const chromium = { ...devices['Desktop Chrome'] };
const edge = { ...devices['Desktop Edge'], channel: 'msedge' };
const firefox = { ...devices['Desktop Firefox'] };

// scripts/web/recorrer.ps1 asks for what needs something more than "npm run e2e".
const previousChrome = process.env['WLP_PREVIOUS_CHROME'];
const needsRealBrowsers = process.env['WLP_REAL_BROWSERS'] === '1';
const isMeasuring = process.env['WLP_MANUAL_CHECKS'] === '1';

export default defineConfig({
  testDir: 'e2e',
  outputDir: 'tmp/e2e',
  fullyParallel: true,
  // Each one calculates keys, which take a processor and 64 MiB.
  workers: Math.min(6, Math.ceil(availableParallelism() / 2)),
  timeout: 60_000,
  expect: { timeout: 20_000 },
  forbidOnly: true,
  use: {
    baseURL: `http://localhost:${PORT}`,
    locale: 'es',
    screenshot: 'only-on-failure',
  },
  // Playwright gives each test a new profile, and never uses the one of the user.
  projects: [
    { name: 'Chromium', testMatch: SPECS, use: chromium },
    { name: 'Edge', testMatch: SPECS, use: edge },
    // Only Chromium lets a test reduce the space (QA-12).
    { name: 'Firefox', testMatch: SPECS, grepInvert: /US-001 QA-12\b/, use: firefox },
    ...(previousChrome
      ? [
          {
            name: 'Chrome anterior',
            testMatch: SPECS,
            grep: /US-001 QA-0[17]\b/,
            use: { ...chromium, launchOptions: { executablePath: previousChrome } },
          },
        ]
      : []),
    ...(needsRealBrowsers
      ? [
          {
            name: 'Chromium real',
            testMatch: '**/killed-browser.ts',
            use: { ...chromium, channel: 'chromium' },
          },
          { name: 'Edge real', testMatch: '**/killed-browser.ts', use: edge },
          { name: 'Firefox real', testMatch: '**/killed-browser.ts', use: firefox },
        ]
      : []),
    ...(isMeasuring ? [{ name: 'Medida', testMatch: '**/*.measurement.ts', use: chromium }] : []),
  ],
  webServer: {
    command: `npx ng serve --configuration production --port ${PORT} --live-reload false`,
    url: `http://localhost:${PORT}`,
    reuseExistingServer: false,
    timeout: 120_000,
  },
});
