package com.estebancoloradogonzalez.whitelightpassmobile.storage

import com.estebancoloradogonzalez.whitelightpassmobile.ErrorCode
import com.estebancoloradogonzalez.whitelightpassmobile.ErrorMessages
import com.estebancoloradogonzalez.whitelightpassmobile.Result

/** The storage of the tests. It can be told to fail. */
class InMemoryDeviceStorage : DeviceStorage {
    var vaultCopy: ByteArray? = null
    var deviceData: DeviceData? = null
    var failsToSaveCopy = false
    var failsToSaveDeviceData = false
    var failsToRead = false

    /** Told just before the device data are written, also if that fails. */
    var onDeviceDataWriting: () -> Unit = {}
    var copyWriteCount = 0
        private set

    override fun hasVaultCopy(): Result<Boolean> = if (failsToRead) copyNotReadable() else Result.Success(vaultCopy != null)

    override fun readVaultCopy(): Result<ByteArray> {
        val copy = vaultCopy
        return if (failsToRead || copy == null) copyNotReadable() else Result.Success(copy.copyOf())
    }

    override fun writeVaultCopy(copy: ByteArray): Result<Unit> {
        if (failsToSaveCopy) return Result.Failure(ErrorCode.NOT_SAVED)
        vaultCopy = copy.copyOf()
        copyWriteCount++
        return Result.Success(Unit)
    }

    override fun readDeviceData() = deviceData

    override fun writeDeviceData(data: DeviceData): Result<Unit> {
        onDeviceDataWriting()
        if (failsToSaveDeviceData) return Result.Failure(ErrorCode.NOT_SAVED)
        deviceData = data
        return Result.Success(Unit)
    }

    override fun deleteDeviceData(): Result<Unit> {
        deviceData = null
        return Result.Success(Unit)
    }

    private fun copyNotReadable() = Result.Failure(ErrorCode.STATE_NOT_ALLOWED, ErrorMessages.COPY_NOT_READABLE)
}
