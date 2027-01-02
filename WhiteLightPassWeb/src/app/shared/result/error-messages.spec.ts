import { ErrorCode } from './error-code';
import { ERROR_DETAILS, ERROR_MESSAGES } from './error-messages';
import { ContractError } from './result';

describe('error messages', () => {
  it('given an error, when asking its message, then it is the agreed one', () => {
    // Given, When, Then
    expect(ERROR_MESSAGES).toEqual({
      [ErrorCode.InvalidData]: 'Revisa los datos marcados.',
      [ErrorCode.MissingConfirmation]: 'Falta aceptar las advertencias.',
      [ErrorCode.IncorrectUnlock]: 'La frase maestra no es correcta. Vuelve a intentarlo.',
      [ErrorCode.TamperedCopy]:
        'La copia de la bóveda está alterada o dañada. No se puede abrir y no se ha modificado.',
      [ErrorCode.VaultAlreadyExists]: 'Ya hay una bóveda en este dispositivo.',
      [ErrorCode.StateNotAllowed]: 'Esta acción no se puede hacer ahora.',
      [ErrorCode.NotSaved]:
        'La bóveda no se guardó en este dispositivo. Puede que falte espacio: libéralo y vuelve a intentarlo.',
    });
  });

  it('given the details, when reading them, then they are the agreed ones', () => {
    // Given, When, Then
    expect(ERROR_DETAILS).toEqual({
      passphraseMissing: 'Falta la frase maestra',
      noRecoveryWarning:
        'Sin la frase maestra, nadie podrá recuperar la bóveda. No hay pistas ni otra forma de abrirla.',
      browserWarning:
        'En un navegador web no se puede garantizar que el equipo no guarde secretos descifrados.',
      newerAppNeeded:
        'Esta copia de la bóveda necesita una versión más nueva de WhiteLightPass. Actualízalo para abrirla.',
      copyNotReadable: 'El dispositivo no dejó leer la copia de la bóveda. Vuelve a intentarlo.',
      notEnoughMemory:
        'El dispositivo no tiene memoria suficiente. Cierra otras aplicaciones y vuelve a intentarlo.',
    });
  });

  it('given an error with a detail, when showing it whole, then the detail goes after', () => {
    // Given
    const error = new ContractError(ErrorCode.StateNotAllowed, [ERROR_DETAILS.copyNotReadable]);

    // When, Then
    expect(error.fullMessage).toBe(
      'Esta acción no se puede hacer ahora. El dispositivo no dejó leer la copia de la bóveda. Vuelve a intentarlo.',
    );
  });
});
