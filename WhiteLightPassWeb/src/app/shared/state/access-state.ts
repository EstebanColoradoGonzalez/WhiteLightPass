/** EstadoAcceso of the domain model, with the names of EST-42. */
export const ACCESS_STATES = ['NO_VAULT', 'LOCKED', 'OPEN', 'TAMPERED_COPY', 'REMOVING'] as const;

export type AccessState = (typeof ACCESS_STATES)[number];
