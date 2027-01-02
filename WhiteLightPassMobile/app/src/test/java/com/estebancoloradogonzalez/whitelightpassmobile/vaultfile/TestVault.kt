package com.estebancoloradogonzalez.whitelightpassmobile.vaultfile

import com.estebancoloradogonzalez.whitelightpassmobile.history.History
import com.estebancoloradogonzalez.whitelightpassmobile.value
import com.goterl.lazysodium.SodiumJava
import java.util.UUID

/** Invented vaults for the tests (EST-39). They use the fewest passes, to be fast. */
object TestVault {
    /** Frase A of the test cases. */
    const val PASSPHRASE_A = "Canci\u00F3n verde bajo la lluvia 27"

    /** Frase A with the accent as a separate character. */
    const val PASSPHRASE_A_WITH_SEPARATE_ACCENT = "Cancio\u0301n verde bajo la lluvia 27"

    /** Frase B of the test cases. */
    const val PASSPHRASE_B = "Siete faros miran al norte"

    const val CHECKSUM_SIZE = 32
    const val KEY_PASSES_POSITION = 71

    val libsodium = Libsodium(SodiumJava())
    val vaultFile = VaultFile(libsodium)

    private val salt = ByteArray(VaultKey.SALT_SIZE) { (it + 1).toByte() }

    fun key(passphrase: String = PASSPHRASE_A): VaultKey = VaultKey.derive(libsodium, passphrase, salt, VaultKey.MIN_KEY_PASSES).value()

    fun header(
        key: VaultKey,
        keyPasses: Int = VaultKey.MIN_KEY_PASSES,
    ) = VaultHeader(
        vaultId = UUID.fromString("3f0c2a51-7c1e-4d6b-9a37-5b1d2e8f4c60"),
        protectionId = UUID.fromString("a1b2c3d4-e5f6-4789-8abc-def012345678"),
        keySalt = salt,
        keyPasses = keyPasses,
        keyCheck = key.keyCheck,
        nonce = ByteArray(VaultFile.NONCE_SIZE) { (it + 1).toByte() },
    )

    fun copy(
        passphrase: String = PASSPHRASE_A,
        history: History = History.EMPTY,
    ): ByteArray = key(passphrase).use { vaultFile.write(header(it), it, history) }

    /** Another copy with some bytes replaced, as whoever alters it on purpose would leave it. */
    fun alter(
        copy: ByteArray,
        position: Int,
        value: ByteArray,
        recalculateChecksum: Boolean,
    ): ByteArray {
        val altered = copy.copyOf()
        value.copyInto(altered, position)
        if (recalculateChecksum) {
            val end = altered.size - CHECKSUM_SIZE
            libsodium.blake2b(altered, size = end).copyInto(altered, end)
        }
        return altered
    }
}
