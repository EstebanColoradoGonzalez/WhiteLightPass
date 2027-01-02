/** The errors of the interfaces contract (4.2) that the application can give. */
export enum ErrorCode {
  /** ERR-DATOS-INVALIDOS */
  InvalidData,
  /** ERR-FALTA-CONFIRMAR */
  MissingConfirmation,
  /** ERR-APERTURA-INCORRECTA */
  IncorrectUnlock,
  /** ERR-COPIA-ALTERADA */
  TamperedCopy,
  /** ERR-YA-HAY-BOVEDA */
  VaultAlreadyExists,
  /** ERR-ESTADO-NO-PERMITE */
  StateNotAllowed,
  /** ERR-NO-SE-GUARDO */
  NotSaved,
}
