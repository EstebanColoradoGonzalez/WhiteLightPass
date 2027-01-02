// jsdom has its own Uint8Array, and TextEncoder answers with the one of Node.js. libsodium takes only one of
// them as bytes. In a browser there is only one.
globalThis.Uint8Array = new TextEncoder().encode('').constructor as Uint8ArrayConstructor;

// jsdom does not have it. The tests of e2e/ use the one of each browser.
HTMLDialogElement.prototype.showModal ??= function (this: HTMLDialogElement) {
  this.open = true;
};

// The keys are calculated for real (EST-37), and several files of tests do it at once.
vi.setConfig({ testTimeout: 60_000, hookTimeout: 60_000 });
