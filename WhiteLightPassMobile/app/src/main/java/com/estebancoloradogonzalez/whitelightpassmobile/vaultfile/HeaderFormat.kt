package com.estebancoloradogonzalez.whitelightpassmobile.vaultfile

import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.util.UUID

/** The signature and the header as bytes, with the positions of FORMAT.md. */
internal object HeaderFormat {
    const val SALT_SIZE = 16
    const val KEY_CHECK_SIZE = 32
    const val NONCE_SIZE = 24

    private const val CURRENT_VERSION = 1
    private const val ID_LENGTH_SIZE = 2
    private const val RANDOM_UUID_VERSION = 4
    private const val STANDARD_UUID_VARIANT = 2

    private const val FORMAT_VERSION_POSITION = 8
    private const val VAULT_ID_POSITION = 10
    private const val PREVIOUS_FILE_IDS_POSITION = 133

    private val signature = "WLPVAULT".toByteArray(Charsets.US_ASCII)

    fun hasSignature(copy: ByteArray) = signature.indices.all { copy[it] == signature[it] }

    fun isNewerVersion(copy: ByteArray) = readVersion(copy) > CURRENT_VERSION

    fun write(header: VaultHeader): ByteArray {
        val ids = header.previousFileIds.map { it.toByteArray(Charsets.UTF_8) }
        val buffer = ByteBuffer.allocate(PREVIOUS_FILE_IDS_POSITION + ids.sumOf { ID_LENGTH_SIZE + it.size })
        buffer.put(signature)
        buffer.putUnsignedShort(CURRENT_VERSION)
        buffer.putUuid(header.vaultId)
        buffer.put(if (header.requiresKeyFile) 1 else 0)
        buffer.putInt(header.protectionLevel.toInt())
        buffer.putUuid(header.protectionId)
        buffer.putInt(header.protectionNumber.toInt())
        buffer.putInt(header.replacedProtectionNumber.toInt())
        buffer.put(header.keySalt)
        buffer.putInt(header.keyPasses)
        buffer.put(header.keyCheck)
        buffer.put(header.nonce)
        buffer.putUnsignedShort(ids.size)
        ids.forEach {
            buffer.putUnsignedShort(it.size)
            buffer.put(it)
        }
        return buffer.array()
    }

    /**
     * Reads the header, or answers null if a value is outside the table of FORMAT.md.
     *
     * @param end where the encrypted content ends: the header cannot go beyond it.
     */
    fun read(
        copy: ByteArray,
        end: Int,
    ): ReadHeader? {
        if (readVersion(copy) != CURRENT_VERSION) return null
        val buffer = ByteBuffer.wrap(copy, VAULT_ID_POSITION, end - VAULT_ID_POSITION)
        val vaultId = buffer.getUuid()
        val requiresKeyFile = buffer.get().toInt()
        val protectionLevel = buffer.getInt().toUInt()
        val protectionId = buffer.getUuid()
        val protectionNumber = buffer.getInt().toUInt()
        val replacedProtectionNumber = buffer.getInt().toUInt()
        val keySalt = buffer.getBytes(SALT_SIZE)
        // Without a sign: a huge number must not become a negative one.
        val keyPasses = buffer.getInt().toUInt()
        val areValid =
            isRandomUuid(vaultId) &&
                isRandomUuid(protectionId) &&
                requiresKeyFile in 0..1 &&
                protectionLevel > 0u &&
                protectionNumber > 0u &&
                keyPasses in VaultKey.MIN_KEY_PASSES.toUInt()..VaultKey.MAX_KEY_PASSES.toUInt()
        if (!areValid) return null

        val keyCheck = buffer.getBytes(KEY_CHECK_SIZE)
        val nonce = buffer.getBytes(NONCE_SIZE)
        val previousFileIds = readPreviousFileIds(buffer) ?: return null
        val header =
            VaultHeader(
                vaultId = vaultId,
                requiresKeyFile = requiresKeyFile == 1,
                protectionLevel = protectionLevel,
                protectionId = protectionId,
                protectionNumber = protectionNumber,
                replacedProtectionNumber = replacedProtectionNumber,
                keySalt = keySalt,
                keyPasses = keyPasses.toInt(),
                keyCheck = keyCheck,
                nonce = nonce,
                previousFileIds = previousFileIds,
            )
        return ReadHeader(header, size = buffer.position())
    }

    private fun readVersion(copy: ByteArray) =
        ByteBuffer
            .wrap(copy)
            .getShort(FORMAT_VERSION_POSITION)
            .toUShort()
            .toInt()

    private fun isRandomUuid(id: UUID) = id.version() == RANDOM_UUID_VERSION && id.variant() == STANDARD_UUID_VARIANT

    private fun readPreviousFileIds(buffer: ByteBuffer): List<String>? =
        List(buffer.getUnsignedShort()) {
            if (buffer.remaining() < ID_LENGTH_SIZE) return null
            val length = buffer.getUnsignedShort()
            if (buffer.remaining() < length) return null
            readText(buffer.getBytes(length)) ?: return null
        }

    private fun readText(bytes: ByteArray): String? =
        try {
            bytes.decodeToString(throwOnInvalidSequence = true)
        } catch (_: CharacterCodingException) {
            null
        }

    private fun ByteBuffer.getUnsignedShort() = getShort().toUShort().toInt()

    private fun ByteBuffer.putUnsignedShort(value: Int) {
        require(value in 0..UShort.MAX_VALUE.toInt()) { "It does not fit in the header" }
        putShort(value.toShort())
    }

    private fun ByteBuffer.getUuid() = UUID(getLong(), getLong())

    private fun ByteBuffer.putUuid(id: UUID) {
        putLong(id.mostSignificantBits)
        putLong(id.leastSignificantBits)
    }

    private fun ByteBuffer.getBytes(size: Int) = ByteArray(size).also { get(it) }
}

/** A header and how many bytes it takes, with the signature. */
internal class ReadHeader(
    val header: VaultHeader,
    val size: Int,
)
