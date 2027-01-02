package com.estebancoloradogonzalez.whitelightpassmobile.access

import com.estebancoloradogonzalez.whitelightpassmobile.Result
import com.estebancoloradogonzalez.whitelightpassmobile.vaultfile.Libsodium
import com.estebancoloradogonzalez.whitelightpassmobile.vaultfile.VaultKey
import kotlin.math.ceil
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/** Chooses how many passes make the key slow enough in this device (RNF-03). */
class KeyCalibration(
    private val clock: Clock,
    private val libsodium: Libsodium,
) {
    /** Calculates the key of a new protection, with the passes that this device needs. */
    fun deriveNewKey(
        passphrase: String,
        salt: ByteArray,
    ): Result<CalibratedKey> {
        var fastest = Duration.INFINITE
        repeat(MEASUREMENT_COUNT) {
            val (measured, elapsed) = deriveTimed(passphrase, salt, VaultKey.MIN_KEY_PASSES)
            when (measured) {
                is Result.Failure -> return measured
                is Result.Success -> measured.value.close()
            }
            fastest = minOf(fastest, elapsed)
        }

        var passes = passesFor(fastest, VaultKey.MIN_KEY_PASSES)
        var attempt = 1
        while (true) {
            val (derived, elapsed) = deriveTimed(passphrase, salt, passes)
            val key =
                when (derived) {
                    is Result.Failure -> return derived
                    is Result.Success -> derived.value
                }
            if (elapsed >= minAcceptedTime || attempt == MAX_ATTEMPTS || passes == VaultKey.MAX_KEY_PASSES) {
                return Result.Success(CalibratedKey(key, passes))
            }
            key.close()
            passes = passesFor(elapsed, passes)
            attempt++
        }
    }

    private fun deriveTimed(
        passphrase: String,
        salt: ByteArray,
        passes: Int,
    ): Pair<Result<VaultKey>, Duration> {
        val start = clock.elapsed()
        val result = VaultKey.derive(libsodium, passphrase, salt, passes)
        return result to clock.elapsed() - start
    }

    companion object {
        private const val MAX_ATTEMPTS = 5
        private const val MEASUREMENT_COUNT = 2

        // RNF-03 asks for 0.5 s. The margin keeps a later check from falling below it.
        private val targetTime = 800.milliseconds
        private val minAcceptedTime = 600.milliseconds

        /** How many passes take the target time, if the measured ones took [elapsed]. */
        internal fun passesFor(
            elapsed: Duration,
            measuredPasses: Int,
        ): Int =
            ceil(measuredPasses * (targetTime / elapsed))
                .coerceIn(VaultKey.MIN_KEY_PASSES.toDouble(), VaultKey.MAX_KEY_PASSES.toDouble())
                .toInt()
    }
}

/** A new key and the passes that it took. */
class CalibratedKey(
    val key: VaultKey,
    val passes: Int,
) {
    override fun toString() = "CalibratedKey($passes passes)"
}
