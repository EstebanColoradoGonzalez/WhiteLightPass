package com.estebancoloradogonzalez.whitelightpassmobile.vaultfile

import com.goterl.lazysodium.Sodium
import com.goterl.lazysodium.SodiumAndroid
import com.sun.jna.NativeLong
import com.sun.jna.Pointer

/**
 * The functions of libsodium that FORMAT.md uses. The only class that calls it.
 *
 * Receives the library because the PC, where most tests run, needs another one than the phone.
 */
class Libsodium(
    private val sodium: Sodium,
) {
    /** Answers null if the device does not give the memory: libsodium only fails here for that reason. */
    internal fun argon2id(
        passphrase: ByteArray,
        salt: ByteArray,
        passes: Int,
    ): ByteArray? {
        val key = ByteArray(KEY_SIZE)
        val code =
            sodium.crypto_pwhash(
                key,
                key.size.toLong(),
                passphrase,
                passphrase.size.toLong(),
                salt,
                passes.toLong(),
                NativeLong(KEY_MEMORY_BYTES),
                ARGON2ID_VERSION_13,
            )
        return key.takeIf { code == 0 }
    }

    /** BLAKE2b-256 of the first [size] bytes of the message. */
    internal fun blake2b(
        message: ByteArray,
        key: ByteArray? = null,
        size: Int = message.size,
    ): ByteArray {
        val hash = ByteArray(HASH_SIZE)
        val code = sodium.crypto_generichash(hash, hash.size, message, size.toLong(), key, key?.size ?: 0)
        check(code == 0) { "BLAKE2b failed" }
        return hash
    }

    /** XChaCha20-Poly1305. The tag goes after the encrypted content. */
    internal fun encrypt(
        content: ByteArray,
        associatedData: ByteArray,
        nonce: ByteArray,
        key: ByteArray,
    ): ByteArray {
        val encrypted = ByteArray(content.size + TAG_SIZE)
        val code =
            sodium.crypto_aead_xchacha20poly1305_ietf_encrypt(
                encrypted,
                null,
                content,
                content.size.toLong(),
                associatedData,
                associatedData.size.toLong(),
                null,
                nonce,
                key,
            )
        check(code == 0) { "XChaCha20-Poly1305 failed" }
        return encrypted
    }

    /** Answers null if the content or the associated data are not the ones that were encrypted. */
    internal fun decrypt(
        encrypted: ByteArray,
        associatedData: ByteArray,
        nonce: ByteArray,
        key: ByteArray,
    ): ByteArray? {
        val content = ByteArray(encrypted.size - TAG_SIZE)
        val code =
            sodium.crypto_aead_xchacha20poly1305_ietf_decrypt(
                content,
                null,
                null,
                encrypted,
                encrypted.size.toLong(),
                associatedData,
                associatedData.size.toLong(),
                nonce,
                key,
            )
        return content.takeIf { code == 0 }
    }

    /** Compares in constant time. */
    internal fun areEqual(
        first: ByteArray,
        second: ByteArray,
    ) = first.size == second.size && sodium.sodium_memcmp(first, second, first.size) == 0

    /** Moves the key to protected memory. Answers null if the device does not give it. */
    internal fun protect(key: ByteArray): ProtectedKey? {
        val memory = sodium.sodium_malloc(key.size) ?: return null
        memory.write(0, key, 0, key.size)
        sodium.sodium_mprotect_noaccess(memory)
        return ProtectedKey(memory, key.size)
    }

    /** A key that nobody can read in memory, except while it is used (ADR-010). */
    internal inner class ProtectedKey(
        private val memory: Pointer,
        private val size: Int,
    ) : AutoCloseable {
        private var isClosed = false

        fun <T> use(action: (ByteArray) -> T): T {
            check(!isClosed) { "The key was already forgotten" }
            sodium.sodium_mprotect_readonly(memory)
            val key = memory.getByteArray(0, size)
            sodium.sodium_mprotect_noaccess(memory)
            try {
                return action(key)
            } finally {
                key.fill(0)
            }
        }

        // sodium_free also erases the memory.
        override fun close() {
            if (isClosed) return
            isClosed = true
            sodium.sodium_free(memory)
        }
    }

    companion object {
        internal const val TAG_SIZE = 16
        internal const val HASH_SIZE = 32

        private const val KEY_SIZE = 32
        private const val KEY_MEMORY_BYTES = 67_108_864L
        private const val ARGON2ID_VERSION_13 = 2

        /** The library of the phone. */
        fun forAndroid() = Libsodium(SodiumAndroid())
    }
}
