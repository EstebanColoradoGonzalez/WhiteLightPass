namespace WhiteLightPassDesktop.Core;

/// <summary>The errors of the interfaces contract (4.2) that the application can give.</summary>
public enum ErrorCode
{
    /// <summary>ERR-DATOS-INVALIDOS</summary>
    InvalidData,

    /// <summary>ERR-FALTA-CONFIRMAR</summary>
    MissingConfirmation,

    /// <summary>ERR-APERTURA-INCORRECTA</summary>
    IncorrectUnlock,

    /// <summary>ERR-COPIA-ALTERADA</summary>
    TamperedCopy,

    /// <summary>ERR-YA-HAY-BOVEDA</summary>
    VaultAlreadyExists,

    /// <summary>ERR-ESTADO-NO-PERMITE</summary>
    StateNotAllowed,

    /// <summary>ERR-NO-SE-GUARDO</summary>
    NotSaved,
}
