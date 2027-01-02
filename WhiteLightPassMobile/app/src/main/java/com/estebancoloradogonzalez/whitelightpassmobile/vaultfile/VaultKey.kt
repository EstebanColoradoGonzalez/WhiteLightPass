package com.estebancoloradogonzalez.whitelightpassmobile.vaultfile

import com.estebancoloradogonzalez.whitelightpassmobile.ErrorCode
import com.estebancoloradogonzalez.whitelightpassmobile.ErrorMessages
import com.estebancoloradogonzalez.whitelightpassmobile.Result
import java.text.Normalizer

/** The key of an open vault, in protected memory of libsodium until it is closed (ADR-010). */
class VaultKey private constructor(
    private val libsodium: Libsodium,
    private val encryptionKey: Libsodium.ProtectedKey,
    /** Proves that a passphrase is the right one. Goes in the header, in sight of anyone. */
    val keyCheck: ByteArray,
) : AutoCloseable {
    override fun close() = encryptionKey.close()

    override fun toString() = "VaultKey"

    internal fun matches(keyCheck: ByteArray) = libsodium.areEqual(this.keyCheck, keyCheck)

    internal fun encrypt(
        content: ByteArray,
        associatedData: ByteArray,
        nonce: ByteArray,
    ): ByteArray = encryptionKey.use { libsodium.encrypt(content, associatedData, nonce, it) }

    internal fun decrypt(
        encrypted: ByteArray,
        associatedData: ByteArray,
        nonce: ByteArray,
    ): ByteArray? = encryptionKey.use { libsodium.decrypt(encrypted, associatedData, nonce, it) }

    companion object {
        /** The fewest passes of Argon2id that a copy may ask for. */
        const val MIN_KEY_PASSES = 3

        /** The most passes. Without it, whoever alters a copy chooses how long the device works. */
        const val MAX_KEY_PASSES = 512

        const val SALT_SIZE = HeaderFormat.SALT_SIZE

        private const val REPLACEMENT_CHARACTER = '\uFFFD'

        private val encryptionKeyLabel = "WhiteLightPass/v1/encryption-key".toByteArray(Charsets.US_ASCII)
        private val keyCheckLabel = "WhiteLightPass/v1/key-check".toByteArray(Charsets.US_ASCII)

        /** Calculates the key. Slow on purpose: that is what stops whoever tries to guess (RNF-03). */
        fun derive(
            libsodium: Libsodium,
            passphrase: String,
            salt: ByteArray,
            passes: Int,
        ): Result<VaultKey> {
            require(passes in MIN_KEY_PASSES..MAX_KEY_PASSES) { "Passes out of range" }
            val passphraseBytes = toBytes(passphrase)
            val accessKey = libsodium.argon2id(passphraseBytes, salt, passes)
            passphraseBytes.fill(0)
            val key = accessKey?.let { fromAccessKey(libsodium, it) }
            return if (key == null) {
                Result.Failure(ErrorCode.STATE_NOT_ALLOWED, ErrorMessages.NOT_ENOUGH_MEMORY)
            } else {
                Result.Success(key)
            }
        }

        private fun fromAccessKey(
            libsodium: Libsodium,
            accessKey: ByteArray,
        ): VaultKey? {
            val encryptionKey = libsodium.blake2b(encryptionKeyLabel, accessKey)
            val keyCheck = libsodium.blake2b(keyCheckLabel, accessKey)
            accessKey.fill(0)
            val protectedKey = libsodium.protect(encryptionKey)
            encryptionKey.fill(0)
            return protectedKey?.let { VaultKey(libsodium, it, keyCheck) }
        }

        // Each language treats a lone surrogate in its own way, so it becomes U+FFFD before anything else.
        private fun toBytes(passphrase: String): ByteArray {
            val wellFormed =
                buildString(passphrase.length) {
                    passphrase.forEachIndexed { index, character ->
                        append(if (isLoneSurrogate(passphrase, index)) REPLACEMENT_CHARACTER else character)
                    }
                }
            return Normalizer.normalize(wellFormed, Normalizer.Form.NFC).toByteArray(Charsets.UTF_8)
        }

        private fun isLoneSurrogate(
            text: String,
            index: Int,
        ): Boolean {
            val character = text[index]
            return when {
                character.isHighSurrogate() -> text.getOrNull(index + 1)?.isLowSurrogate() != true
                character.isLowSurrogate() -> text.getOrNull(index - 1)?.isHighSurrogate() != true
                else -> false
            }
        }
    }
}
