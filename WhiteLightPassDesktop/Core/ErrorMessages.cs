namespace WhiteLightPassDesktop.Core;

using System;

/// <summary>What the user reads for each error, and the details that go with them.</summary>
public static class ErrorMessages
{
    public const string PassphraseMissing = "Falta la frase maestra";

    public const string NoRecoveryWarning =
        "Sin la frase maestra, nadie podrá recuperar la bóveda. No hay pistas ni otra forma de abrirla.";

    public const string NewerAppNeeded =
        "Esta copia de la bóveda necesita una versión más nueva de WhiteLightPass. Actualízalo para abrirla.";

    public const string CopyNotReadable =
        "El dispositivo no dejó leer la copia de la bóveda. Vuelve a intentarlo.";

    public const string NotEnoughMemory =
        "El dispositivo no tiene memoria suficiente. Cierra otras aplicaciones y vuelve a intentarlo.";

    public static string For(ErrorCode code) => code switch
    {
        ErrorCode.InvalidData => "Revisa los datos marcados.",
        ErrorCode.MissingConfirmation => "Falta aceptar las advertencias.",
        ErrorCode.IncorrectUnlock => "La frase maestra no es correcta. Vuelve a intentarlo.",
        ErrorCode.TamperedCopy =>
            "La copia de la bóveda está alterada o dañada. No se puede abrir y no se ha modificado.",
        ErrorCode.VaultAlreadyExists => "Ya hay una bóveda en este dispositivo.",
        ErrorCode.StateNotAllowed => "Esta acción no se puede hacer ahora.",
        ErrorCode.NotSaved =>
            "La bóveda no se guardó en este dispositivo. Puede que falte espacio: libéralo y vuelve a intentarlo.",
        _ => throw new ArgumentOutOfRangeException(nameof(code)),
    };
}
