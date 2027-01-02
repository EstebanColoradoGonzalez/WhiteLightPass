// @ts-check
const { defineConfig } = require('eslint/config');
const tseslint = require('typescript-eslint');
const angular = require('angular-eslint');

const features = ['vault', 'passwords', 'access', 'credentials', 'sync', 'device'];

/** Matches a relative import that goes through one of these folders. */
const through = (...folders) => `^\\.{1,2}/(.*/)?(${folders.join('|')})(/|$)`;
const except = (...allowed) => features.filter((feature) => !allowed.includes(feature));

// What each folder may not import (EST-16, EST-43): the tables of the blueprint, 5.3, and "Depende de", 5.1.
const layers = [
  // app.config.ts connects the components, so it is the only file that may know them all.
  { files: ['!(app.config)', 'core/**/*'], forbidden: [through('vault', 'components')] },
  { files: ['shared/**/*'], forbidden: [through('core', 'features')] },

  // COM-10, COM-11, COM-12 and COM-09.
  layerOfLogic('vault/history', [...except('vault'), 'vault-file', 'storage', 'cloud']),
  layerOfLogic('vault/vault-file', [...except('vault'), 'storage', 'cloud']),
  layerOfLogic('vault/storage', [...except('vault'), 'history', 'vault-file', 'cloud']),
  layerOfLogic('vault/cloud', [...except('vault'), 'history']),
  // COM-05, COM-03, COM-04, COM-06, COM-08 and COM-02.
  layerOfLogic('passwords/shared', except('passwords')),
  layerOfLogic('access/shared', except('access', 'vault', 'passwords')),
  layerOfLogic('credentials/credentials', [
    ...except('credentials', 'access', 'vault', 'passwords'),
    ...['delivery', 'vault-file', 'storage', 'cloud'],
  ]),
  layerOfLogic('credentials/delivery', [
    ...except('credentials', 'vault'),
    ...['history', 'vault-file', 'cloud'],
  ]),
  layerOfLogic('sync/shared', except('sync', 'access', 'vault', 'passwords')),
  layerOfLogic('device/shared', [
    ...except('device', 'access', 'credentials', 'sync', 'vault'),
    ...['credentials/credentials', 'history', 'vault-file', 'cloud'],
  ]),

  // COM-01: the screens use the logic of their feature and of the ones it may use, never the vault.
  layerOfScreens('passwords', []),
  layerOfScreens('access', ['passwords']),
  layerOfScreens('credentials', ['access', 'passwords']),
  layerOfScreens('sync', ['access', 'passwords']),
  layerOfScreens('device', ['access', 'credentials', 'sync']),
];

function layerOfLogic(folder, forbidden) {
  return {
    files: [`features/${folder}/**/*`],
    forbidden: [through('core', 'components', ...forbidden)],
  };
}

function layerOfScreens(feature, usable) {
  return {
    files: [`features/${feature}/components/**/*`, `features/${feature}/*`],
    forbidden: [
      through('core', ...except(feature, ...usable)),
      `^\\.{1,2}/(.*/)?(${except(feature).join('|')})/components(/|$)`,
    ],
  };
}

// What only one component may use, and where (EST-17, EST-31).
const network = {
  owner: 'features/vault/cloud/',
  globals: ['fetch', 'XMLHttpRequest', 'WebSocket', 'WebTransport', 'EventSource'],
  properties: [['navigator', 'sendBeacon']],
  packages: ['^@angular/common/http'],
};
const storage = {
  owner: 'features/vault/storage/',
  globals: ['indexedDB', 'localStorage', 'sessionStorage', 'caches', 'cookieStore'],
  properties: [
    ['document', 'cookie'],
    ['navigator', 'storage'],
  ],
  packages: [],
};
const clipboard = {
  owner: 'features/credentials/delivery/',
  globals: [],
  properties: [
    ['navigator', 'clipboard'],
    ['document', 'execCommand'],
  ],
  packages: [],
};
const encryption = {
  owner: 'features/vault/vault-file/',
  globals: [],
  properties: [['crypto', 'subtle']],
  packages: ['^libsodium'],
};
// EST-18: these components receive the time as a parameter.
const clockless = [
  'features/passwords/shared/',
  'features/vault/history/',
  'features/vault/vault-file/',
];
const clock = { owner: '', globals: ['Date', 'performance'], properties: [], packages: [] };

/** The rules of a folder. ESLint does not add up two settings of one rule, so each folder gets all of them. */
function rulesFor(folder, forbidden) {
  const reserved = [network, storage, clipboard, encryption].filter(
    (it) => !folder.startsWith(it.owner),
  );
  if (clockless.some((it) => folder.startsWith(it))) reserved.push(clock);
  const message = 'The architecture does not allow it here (coding-standards.md, section 4).';
  const imports = [...forbidden, ...reserved.flatMap((it) => it.packages)];
  return {
    'no-restricted-imports': ['error', { patterns: imports.map((regex) => ({ regex, message })) }],
    // The rule above does not see import().
    'no-restricted-syntax': [
      'error',
      ...imports.map((regex) => ({
        selector: `ImportExpression[source.value=/${regex.replaceAll('/', '\\u002F')}/]`,
        message,
      })),
    ],
    'no-restricted-globals': [
      'error',
      {
        globals: reserved.flatMap((it) => it.globals).map((name) => ({ name, message })),
        checkGlobalObject: true,
      },
    ],
    'no-restricted-properties': [
      'error',
      // EST-44
      {
        object: 'Math',
        property: 'random',
        message: 'It is not safe. Use crypto.getRandomValues.',
      },
      ...reserved
        .flatMap((it) => it.properties)
        .map(([object, property]) => ({ object, property, message })),
    ],
  };
}

module.exports = defineConfig([
  {
    files: ['**/*.ts'],
    extends: [tseslint.configs.recommended, angular.configs.tsRecommended],
    processor: angular.processInlineTemplates,
    // Without them, window.fetch would not be seen as fetch.
    languageOptions: { globals: { window: 'readonly', self: 'readonly' } },
    rules: {
      // EST-30
      'no-console': 'error',
      '@angular-eslint/component-selector': [
        'error',
        { type: 'element', prefix: 'app', style: 'kebab-case' },
      ],
      '@angular-eslint/directive-selector': [
        'error',
        { type: 'attribute', prefix: 'app', style: 'camelCase' },
      ],
    },
  },
  {
    files: ['**/*.html'],
    extends: [angular.configs.templateRecommended, angular.configs.templateAccessibility],
  },
  ...layers.map(({ files, forbidden }) => ({
    files: files.map((file) => `src/app/${file}.ts`),
    // The tests may prepare what they need from any component.
    ignores: ['**/*.spec.ts', '**/testing/**'],
    rules: rulesFor(files[0], forbidden),
  })),
]);
