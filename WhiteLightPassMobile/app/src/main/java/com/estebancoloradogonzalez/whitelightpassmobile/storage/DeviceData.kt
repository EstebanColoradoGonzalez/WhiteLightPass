package com.estebancoloradogonzalez.whitelightpassmobile.storage

import com.estebancoloradogonzalez.whitelightpassmobile.AccessState
import com.estebancoloradogonzalez.whitelightpassmobile.ConnectionState
import java.util.UUID

/** Dispositivo of the domain model, without the cloud access, which Google keeps in the phone. */
data class DeviceData(
    val accessState: AccessState = AccessState.NO_VAULT,
    val connectionState: ConnectionState = ConnectionState.DISCONNECTED,
    val lockMinutes: Int = 5,
    val clearSeconds: Int = 20,
    val hasClipboardToClear: Boolean = false,
    val confirmedProtectionId: UUID? = null,
    val confirmedProtectionNumber: UInt? = null,
    val unadoptedProtectionNumber: UInt? = null,
    val pendingChangeIds: List<UUID> = emptyList(),
) {
    companion object {
        /** What a device has before it is used for the first time (domain model, 6.1). */
        val INITIAL = DeviceData()
    }
}
