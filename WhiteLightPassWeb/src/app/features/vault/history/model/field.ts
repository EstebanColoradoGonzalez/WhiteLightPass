/** DatoModificable of the domain model, with the names of EST-41. */
export const FIELDS = ['TITLE', 'USERNAME', 'PASSWORD', 'URL', 'NOTES', 'GROUP', 'NAME'] as const;

export type Field = (typeof FIELDS)[number];
