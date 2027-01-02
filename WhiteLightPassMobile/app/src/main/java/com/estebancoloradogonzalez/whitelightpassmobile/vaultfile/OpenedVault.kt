package com.estebancoloradogonzalez.whitelightpassmobile.vaultfile

import com.estebancoloradogonzalez.whitelightpassmobile.history.History

/** A copy that was opened: its header, its key and its changes. Holds secrets (EST-30). */
class OpenedVault(
    val header: VaultHeader,
    val key: VaultKey,
    val history: History,
) : AutoCloseable {
    override fun close() = key.close()

    override fun toString() = "OpenedVault(${header.vaultId})"
}
