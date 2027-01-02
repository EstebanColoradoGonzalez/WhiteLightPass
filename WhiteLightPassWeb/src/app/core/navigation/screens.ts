import { AccessState } from '../../shared/state/access-state';

/** The addresses that each state allows. The first one is where it leads. */
const ADDRESSES: Readonly<Record<AccessState, readonly [string, ...string[]]>> = {
  NO_VAULT: ['/welcome', '/create'],
  LOCKED: ['/unlock'],
  OPEN: ['/credentials'],
  TAMPERED_COPY: ['/unlock'],
  REMOVING: ['/unlock'],
};

export function firstAddressOf(state: AccessState): string {
  return ADDRESSES[state][0];
}

export function isAllowed(address: string, state: AccessState): boolean {
  const [path] = address.split(/[?#]/);
  return ADDRESSES[state].includes(path);
}
