package com.estebancoloradogonzalez.whitelightpassmobile

/** What the user reads for each error, and the details that go with them. */
object ErrorMessages {
    const val PASSPHRASE_MISSING = "Falta la frase maestra"

    const val NO_RECOVERY_WARNING =
        "Sin la frase maestra, nadie podrá recuperar la bóveda. No hay pistas ni otra forma de abrirla."

    const val NEWER_APP_NEEDED =
        "Esta copia de la bóveda necesita una versión más nueva de WhiteLightPass. Actualízalo para abrirla."

    const val COPY_NOT_READABLE =
        "El dispositivo no dejó leer la copia de la bóveda. Vuelve a intentarlo."

    const val NOT_ENOUGH_MEMORY =
        "El dispositivo no tiene memoria suficiente. Cierra otras aplicaciones y vuelve a intentarlo."

    fun of(code: ErrorCode): String =
        when (code) {
            ErrorCode.INVALID_DATA -> {
                "Revisa los datos marcados."
            }

            ErrorCode.MISSING_CONFIRMATION -> {
                "Falta aceptar las advertencias."
            }

            ErrorCode.INCORRECT_UNLOCK -> {
                "La frase maestra no es correcta. Vuelve a intentarlo."
            }

            ErrorCode.TAMPERED_COPY -> {
                "La copia de la bóveda está alterada o dañada. No se puede abrir y no se ha modificado."
            }

            ErrorCode.VAULT_ALREADY_EXISTS -> {
                "Ya hay una bóveda en este dispositivo."
            }

            ErrorCode.STATE_NOT_ALLOWED -> {
                "Esta acción no se puede hacer ahora."
            }

            ErrorCode.NOT_SAVED -> {
                "La bóveda no se guardó en este dispositivo. " +
                    "Puede que falte espacio: libéralo y vuelve a intentarlo."
            }
        }
}
