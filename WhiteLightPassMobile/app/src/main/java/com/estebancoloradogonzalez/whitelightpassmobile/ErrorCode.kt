package com.estebancoloradogonzalez.whitelightpassmobile

/** The errors of the interfaces contract (4.2) that the application can give. */
enum class ErrorCode {
    /** ERR-DATOS-INVALIDOS */
    INVALID_DATA,

    /** ERR-FALTA-CONFIRMAR */
    MISSING_CONFIRMATION,

    /** ERR-APERTURA-INCORRECTA */
    INCORRECT_UNLOCK,

    /** ERR-COPIA-ALTERADA */
    TAMPERED_COPY,

    /** ERR-YA-HAY-BOVEDA */
    VAULT_ALREADY_EXISTS,

    /** ERR-ESTADO-NO-PERMITE */
    STATE_NOT_ALLOWED,

    /** ERR-NO-SE-GUARDO */
    NOT_SAVED,
}
