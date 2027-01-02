package com.estebancoloradogonzalez.whitelightpassmobile

/** EstadoConexion of the domain model. */
enum class ConnectionState {
    DISCONNECTED,
    CONNECTED,
    AWAITING_PROTECTION,
    CLOUD_TAMPERED,
    CLOUD_COPY_MISSING,
}
