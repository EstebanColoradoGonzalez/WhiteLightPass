package com.estebancoloradogonzalez.whitelightpassmobile.storage

import com.estebancoloradogonzalez.whitelightpassmobile.Result

/** What stays in the device: the encrypted copy and the device data. Each write is whole or nothing. */
interface DeviceStorage {
    /** Says if there is a copy. Fails if the device does not let it be known. */
    fun hasVaultCopy(): Result<Boolean>

    fun readVaultCopy(): Result<ByteArray>

    fun writeVaultCopy(copy: ByteArray): Result<Unit>

    /** Reads the device data, or answers null if there are none or they are not understood. */
    fun readDeviceData(): DeviceData?

    fun writeDeviceData(data: DeviceData): Result<Unit>

    fun deleteDeviceData(): Result<Unit>
}
