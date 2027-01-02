package com.estebancoloradogonzalez.whitelightpassmobile

/** EstadoAcceso of the domain model. */
enum class AccessState {
    NO_VAULT,
    LOCKED,
    OPEN,
    TAMPERED_COPY,
    REMOVING,
}
