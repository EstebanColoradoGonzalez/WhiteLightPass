package com.estebancoloradogonzalez.whitelightpassmobile.access

import android.app.Instrumentation
import android.os.Bundle
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.estebancoloradogonzalez.whitelightpassmobile.PASSPHRASE_A
import com.estebancoloradogonzalez.whitelightpassmobile.PASSPHRASE_B
import com.estebancoloradogonzalez.whitelightpassmobile.Result
import com.estebancoloradogonzalez.whitelightpassmobile.storage.FileDeviceStorage
import com.estebancoloradogonzalez.whitelightpassmobile.vaultfile.Libsodium
import com.estebancoloradogonzalez.whitelightpassmobile.vaultfile.VaultFile
import com.estebancoloradogonzalez.whitelightpassmobile.vaultfile.VaultKey
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.DurationUnit
import kotlin.time.measureTime
import kotlin.time.measureTimedValue

private const val MANUAL_CHECKS = "WLP_MANUAL_CHECKS"
private const val CHECKS_PER_PASSPHRASE = 10

/** Measures the real time of this device (EST-38). Runs by hand, and alone. */
@RunWith(AndroidJUnit4::class)
class KeyTimingMeasurement {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()

    // US-001 QA-11. One test for both measures, so they never compete for the processor.
    @Test
    fun given_a_vault_of_this_device_when_checking_passphrases_then_none_takes_less_than_half_a_second() =
        runBlocking {
            // Given
            assumeTrue(
                "Runs by hand, with $MANUAL_CHECKS",
                InstrumentationRegistry.getArguments().containsKey(MANUAL_CHECKS),
            )
            val folder = File(instrumentation.targetContext.cacheDir, "key-timing")
            try {
                measure(folder)
            } finally {
                folder.deleteRecursively()
            }
            Unit
        }

    private suspend fun measure(folder: File) {
        val libsodium = Libsodium.forAndroid()
        val storage = FileDeviceStorage(folder)
        val access = Access(storage, MonotonicClock, libsodium)
        assertTrue(access.create(PASSPHRASE_A, acceptsNoRecovery = true) is Result.Success)
        val copy = (storage.readVaultCopy() as Result.Success).value
        val header = (VaultFile(libsodium).inspect(copy) as Result.Success).value
        access.lock()

        // When
        val times = mutableListOf<Duration>()
        repeat(CHECKS_PER_PASSPHRASE) {
            times += timeOf(access, PASSPHRASE_A, isCorrect = true)
            access.lock()
            times += timeOf(access, PASSPHRASE_B, isCorrect = false)
        }
        val withMostPasses =
            measureTime {
                val key = VaultKey.derive(libsodium, PASSPHRASE_A, header.keySalt, VaultKey.MAX_KEY_PASSES)
                (key as Result.Success).value.close()
            }

        // Then
        show("Passes: ${header.keyPasses}")
        show("Fastest check: ${inSeconds(times.min())}; slowest: ${inSeconds(times.max())}")
        show("With ${VaultKey.MAX_KEY_PASSES} passes: ${inSeconds(withMostPasses)}")
        times.forEach { assertTrue(inSeconds(it), it >= 500.milliseconds) }
        assertTrue(inSeconds(withMostPasses), withMostPasses <= 60.seconds)
    }

    private suspend fun timeOf(
        access: Access,
        passphrase: String,
        isCorrect: Boolean,
    ): Duration {
        val (result, elapsed) = measureTimedValue { access.unlock(passphrase) }
        assertEquals(isCorrect, result is Result.Success)
        return elapsed
    }

    private fun inSeconds(time: Duration) = time.toString(DurationUnit.SECONDS, decimals = 3)

    /** "am instrument" writes it in the terminal. */
    private fun show(line: String) {
        val status = Bundle()
        status.putString(Instrumentation.REPORT_KEY_STREAMRESULT, "\n$line")
        instrumentation.sendStatus(0, status)
    }
}
