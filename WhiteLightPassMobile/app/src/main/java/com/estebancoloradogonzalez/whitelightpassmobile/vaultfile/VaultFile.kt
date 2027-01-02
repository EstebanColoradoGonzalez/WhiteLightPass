package com.estebancoloradogonzalez.whitelightpassmobile.vaultfile

import com.estebancoloradogonzalez.whitelightpassmobile.ErrorCode
import com.estebancoloradogonzalez.whitelightpassmobile.ErrorMessages
import com.estebancoloradogonzalez.whitelightpassmobile.Result
import com.estebancoloradogonzalez.whitelightpassmobile.history.History

/** Turns a history into an encrypted copy and back. The format is in FORMAT.md. */
class VaultFile(
    private val libsodium: Libsodium,
) {
    /** Writes a copy. The nonce of the header must be new in every save. */
    fun write(
        header: VaultHeader,
        key: VaultKey,
        history: History,
    ): ByteArray {
        val headerBytes = HeaderFormat.write(header)
        val json = ContentFormat.write(history)
        val size = sizeFor(headerBytes.size + json.size + ENDING_SIZE)
        val content = ContentFormat.pad(json, size - headerBytes.size - ENDING_SIZE)
        json.fill(0)
        val encrypted = key.encrypt(content, associatedData = headerBytes, nonce = header.nonce)
        content.fill(0)

        val copy = headerBytes.copyOf(size)
        encrypted.copyInto(copy, destinationOffset = headerBytes.size)
        checksumOf(copy).copyInto(copy, destinationOffset = size - Libsodium.HASH_SIZE)
        return copy
    }

    /** Says what can be known of a copy without the master passphrase: rows 1 to 4 of FORMAT.md. */
    fun inspect(copy: ByteArray): Result<VaultHeader> =
        when (val result = inspectWithSize(copy)) {
            is Result.Failure -> result
            is Result.Success -> Result.Success(result.value.header)
        }

    /** Opens a copy, in the reading order of FORMAT.md. */
    fun open(
        copy: ByteArray,
        passphrase: String,
    ): Result<OpenedVault> {
        val inspected =
            when (val result = inspectWithSize(copy)) {
                is Result.Failure -> return result
                is Result.Success -> result.value
            }
        val header = inspected.header
        val key =
            when (val result = VaultKey.derive(libsodium, passphrase, header.keySalt, header.keyPasses)) {
                is Result.Failure -> return result
                is Result.Success -> result.value
            }
        if (!key.matches(header.keyCheck)) {
            key.close()
            return Result.Failure(ErrorCode.INCORRECT_UNLOCK)
        }

        val history = readHistory(copy, inspected, key)
        if (history == null) {
            key.close()
            return Result.Failure(ErrorCode.TAMPERED_COPY)
        }
        return Result.Success(OpenedVault(header, key, history))
    }

    private fun inspectWithSize(copy: ByteArray): Result<ReadHeader> {
        val isWhole = hasValidSize(copy.size) && HeaderFormat.hasSignature(copy) && hasValidChecksum(copy)
        if (!isWhole) return Result.Failure(ErrorCode.TAMPERED_COPY)
        if (HeaderFormat.isNewerVersion(copy)) return newerAppNeeded()
        val read =
            HeaderFormat.read(copy, end = copy.size - ENDING_SIZE)
                ?: return Result.Failure(ErrorCode.TAMPERED_COPY)
        // US-013 builds the key file. Until then, a copy that needs it comes from a newer application.
        return if (read.header.requiresKeyFile) newerAppNeeded() else Result.Success(read)
    }

    private fun readHistory(
        copy: ByteArray,
        inspected: ReadHeader,
        key: VaultKey,
    ): History? {
        val content =
            key.decrypt(
                encrypted = copy.copyOfRange(inspected.size, copy.size - Libsodium.HASH_SIZE),
                associatedData = copy.copyOf(inspected.size),
                nonce = inspected.header.nonce,
            ) ?: return null
        try {
            return ContentFormat.read(content)
        } finally {
            content.fill(0)
        }
    }

    // The BLAKE2b of everything before it. Finds damage without a key.
    private fun checksumOf(copy: ByteArray) = libsodium.blake2b(copy, size = copy.size - Libsodium.HASH_SIZE)

    private fun hasValidChecksum(copy: ByteArray) =
        checksumOf(copy).contentEquals(copy.copyOfRange(copy.size - Libsodium.HASH_SIZE, copy.size))

    private fun newerAppNeeded() = Result.Failure(ErrorCode.STATE_NOT_ALLOWED, ErrorMessages.NEWER_APP_NEEDED)

    companion object {
        const val NONCE_SIZE = HeaderFormat.NONCE_SIZE

        // RNF-07: the size only says which step the vault is in.
        private const val SMALLEST_SIZE = 1_048_576
        private const val ENDING_SIZE = Libsodium.TAG_SIZE + Libsodium.HASH_SIZE

        private fun hasValidSize(size: Int) = size >= SMALLEST_SIZE && size.countOneBits() == 1

        private fun sizeFor(needed: Int) =
            generateSequence(SMALLEST_SIZE) { Math.multiplyExact(it, 2) }.first { it >= needed }
    }
}
