package com.estebancoloradogonzalez.whitelightpassmobile.device

import com.estebancoloradogonzalez.whitelightpassmobile.AccessState
import com.estebancoloradogonzalez.whitelightpassmobile.ConnectionState

/** The answer of INT-01. */
data class DeviceStatus(
    /** If there is a vault and if it is open. */
    val accessState: AccessState,
    /** How the connection with the cloud is. */
    val connectionState: ConnectionState,
    /** Null without a vault or with a tampered copy. Until US-013, never true. */
    val requiresKeyFile: Boolean?,
    /** Another device changed what opens the vault. */
    val hasUnlockChanged: Boolean,
    /** Changes that did not reach the cloud yet. */
    val pendingChangeCount: Int,
    /** A copied value is still to be cleared. */
    val hasClipboardToClear: Boolean,
)
