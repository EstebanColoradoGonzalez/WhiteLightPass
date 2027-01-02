package com.estebancoloradogonzalez.whitelightpassmobile

import org.junit.Assert.assertEquals
import org.junit.Test

class ErrorMessagesTest {
    @Test
    fun `given an error, when asking its message, then it is the agreed one`() {
        // Given
        val expected =
            mapOf(
                ErrorCode.INVALID_DATA to "Revisa los datos marcados.",
                ErrorCode.MISSING_CONFIRMATION to "Falta aceptar las advertencias.",
                ErrorCode.INCORRECT_UNLOCK to "La frase maestra no es correcta. Vuelve a intentarlo.",
                ErrorCode.TAMPERED_COPY to
                    "La copia de la bóveda está alterada o dañada. No se puede abrir y no se ha modificado.",
                ErrorCode.VAULT_ALREADY_EXISTS to "Ya hay una bóveda en este dispositivo.",
                ErrorCode.STATE_NOT_ALLOWED to "Esta acción no se puede hacer ahora.",
                ErrorCode.NOT_SAVED to
                    "La bóveda no se guardó en este dispositivo. Puede que falte espacio: libéralo y vuelve a intentarlo.",
            )

        // When
        val messages = ErrorCode.entries.associateWith(ErrorMessages::of)

        // Then
        assertEquals(expected, messages)
    }

    @Test
    fun `given the details, when reading them, then they are the agreed ones`() {
        // Given, When, Then
        assertEquals("Falta la frase maestra", ErrorMessages.PASSPHRASE_MISSING)
        assertEquals(
            "Sin la frase maestra, nadie podrá recuperar la bóveda. No hay pistas ni otra forma de abrirla.",
            ErrorMessages.NO_RECOVERY_WARNING,
        )
        assertEquals(
            "Esta copia de la bóveda necesita una versión más nueva de WhiteLightPass. Actualízalo para abrirla.",
            ErrorMessages.NEWER_APP_NEEDED,
        )
        assertEquals(
            "El dispositivo no dejó leer la copia de la bóveda. Vuelve a intentarlo.",
            ErrorMessages.COPY_NOT_READABLE,
        )
        assertEquals(
            "El dispositivo no tiene memoria suficiente. Cierra otras aplicaciones y vuelve a intentarlo.",
            ErrorMessages.NOT_ENOUGH_MEMORY,
        )
    }
}
