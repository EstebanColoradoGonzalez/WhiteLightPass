package com.estebancoloradogonzalez.whitelightpassmobile.storage

import com.estebancoloradogonzalez.whitelightpassmobile.ErrorCode
import com.estebancoloradogonzalez.whitelightpassmobile.ErrorMessages
import com.estebancoloradogonzalez.whitelightpassmobile.Result
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.nio.file.Files
import java.nio.file.NoSuchFileException
import java.nio.file.StandardCopyOption
import java.nio.file.attribute.BasicFileAttributes

/** Keeps the copy and the device data as files of a folder. */
class FileDeviceStorage(
    private val folder: File,
) : DeviceStorage {
    private val vaultFile = File(folder, VAULT_FILE_NAME)
    private val deviceFile = File(folder, DEVICE_FILE_NAME)

    // File.exists would also answer "no" when the device denies the access.
    override fun hasVaultCopy(): Result<Boolean> =
        try {
            Files.readAttributes(vaultFile.toPath(), BasicFileAttributes::class.java)
            Result.Success(true)
        } catch (_: NoSuchFileException) {
            Result.Success(false)
        } catch (_: IOException) {
            copyNotReadable()
        } catch (_: SecurityException) {
            copyNotReadable()
        }

    override fun readVaultCopy(): Result<ByteArray> = read(vaultFile)?.let { Result.Success(it) } ?: copyNotReadable()

    override fun writeVaultCopy(copy: ByteArray): Result<Unit> = write(vaultFile, copy)

    override fun readDeviceData(): DeviceData? = read(deviceFile)?.let(DeviceDataFormat::read)

    override fun writeDeviceData(data: DeviceData): Result<Unit> = write(deviceFile, DeviceDataFormat.write(data))

    override fun deleteDeviceData(): Result<Unit> = if (tryDelete(deviceFile)) Result.Success(Unit) else notSaved()

    private fun read(file: File): ByteArray? =
        try {
            file.readBytes()
        } catch (_: IOException) {
            null
        } catch (_: SecurityException) {
            null
        }

    // RNF-10: the new file is complete and on the disk before it takes the place of the previous one.
    private fun write(
        file: File,
        content: ByteArray,
    ): Result<Unit> {
        val temporary = File(folder, file.name + TEMPORARY_SUFFIX)
        return try {
            Files.createDirectories(folder.toPath())
            FileOutputStream(temporary).use {
                it.write(content)
                it.fd.sync()
            }
            Files.move(
                temporary.toPath(),
                file.toPath(),
                StandardCopyOption.ATOMIC_MOVE,
                StandardCopyOption.REPLACE_EXISTING,
            )
            Result.Success(Unit)
        } catch (_: IOException) {
            discard(temporary)
        } catch (_: SecurityException) {
            discard(temporary)
        }
    }

    private fun discard(temporary: File): Result.Failure {
        // If it cannot be deleted either, the next save overwrites it.
        tryDelete(temporary)
        return notSaved()
    }

    private fun tryDelete(file: File): Boolean =
        try {
            Files.deleteIfExists(file.toPath())
            true
        } catch (_: IOException) {
            false
        } catch (_: SecurityException) {
            false
        }

    private fun notSaved() = Result.Failure(ErrorCode.NOT_SAVED)

    private fun copyNotReadable() = Result.Failure(ErrorCode.STATE_NOT_ALLOWED, ErrorMessages.COPY_NOT_READABLE)

    private companion object {
        const val VAULT_FILE_NAME = "vault.wlp"
        const val DEVICE_FILE_NAME = "device.json"
        const val TEMPORARY_SUFFIX = ".tmp"
    }
}
