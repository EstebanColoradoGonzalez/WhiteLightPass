/** EstadoConexion of the domain model, with the names of EST-42. */
export const CONNECTION_STATES = [
  'DISCONNECTED',
  'CONNECTED',
  'AWAITING_PROTECTION',
  'CLOUD_TAMPERED',
  'CLOUD_COPY_MISSING',
] as const;

export type ConnectionState = (typeof CONNECTION_STATES)[number];
