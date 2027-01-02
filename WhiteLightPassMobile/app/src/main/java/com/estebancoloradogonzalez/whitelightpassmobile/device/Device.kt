package com.estebancoloradogonzalez.whitelightpassmobile.device

import com.estebancoloradogonzalez.whitelightpassmobile.AccessState
import com.estebancoloradogonzalez.whitelightpassmobile.access.Access
import com.estebancoloradogonzalez.whitelightpassmobile.storage.DeviceData
import com.estebancoloradogonzalez.whitelightpassmobile.storage.DeviceStorage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Says how the device is (COM-02). */
class Device(
    private val access: Access,
    private val storage: DeviceStorage,
) {
    /** The status now, and again each time that the access changes. */
    val statusChanges: Flow<DeviceStatus> = access.state.map { getStatus() }

    /** INT-01. Only asks; changes nothing. */
    fun getStatus(): DeviceStatus {
        val data = storage.readDeviceData() ?: DeviceData.INITIAL
        val state = access.state.value
        return DeviceStatus(
            accessState = state,
            connectionState = data.connectionState,
            requiresKeyFile = if (state == AccessState.LOCKED || state == AccessState.OPEN) false else null,
            hasUnlockChanged = data.unadoptedProtectionNumber != null,
            pendingChangeCount = data.pendingChangeIds.size,
            hasClipboardToClear = data.hasClipboardToClear,
        )
    }
}
