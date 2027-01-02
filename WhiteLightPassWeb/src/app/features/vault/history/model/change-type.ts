/** TipoCambio of the domain model, with the names of EST-41. */
export const CHANGE_TYPES = [
  'CREATE',
  'UPDATE',
  'DELETE',
  'ERASE_CREDENTIAL',
  'ERASE_VALUES',
] as const;

export type ChangeType = (typeof CHANGE_TYPES)[number];
