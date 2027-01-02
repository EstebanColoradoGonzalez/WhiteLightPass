package com.estebancoloradogonzalez.whitelightpassmobile.access

import com.estebancoloradogonzalez.whitelightpassmobile.value
import com.estebancoloradogonzalez.whitelightpassmobile.vaultfile.TestVault
import com.estebancoloradogonzalez.whitelightpassmobile.vaultfile.VaultKey
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.time.Duration.Companion.milliseconds

class KeyCalibrationTest {
    private val salt = ByteArray(VaultKey.SALT_SIZE)

    @Test
    fun `given a measured time, when choosing the passes, then they take the target within the limits`() {
        val cases =
            listOf(
                Triple(60, 3, 40),
                Triple(61, 3, 40),
                Triple(59, 3, 41),
                Triple(5_000, 3, VaultKey.MIN_KEY_PASSES),
                Triple(800, 3, VaultKey.MIN_KEY_PASSES),
                Triple(1, 3, VaultKey.MAX_KEY_PASSES),
                Triple(0, 3, VaultKey.MAX_KEY_PASSES),
                Triple(500, 40, 64),
            )
        cases.forEach { (milliseconds, measuredPasses, expected) ->
            // Given, When
            val passes = KeyCalibration.passesFor(milliseconds.milliseconds, measuredPasses)

            // Then
            assertEquals("$milliseconds ms", expected, passes)
        }
    }

    @Test
    fun `given two measurements, when deriving a new key, then the fastest one decides`() {
        // Given
        val clock = clock(1_000, 400, 800)

        // When
        val calibrated = derive(clock)

        // Then
        assertEquals(6, calibrated.passes)
    }

    @Test
    fun `given a key that was too fast, when deriving it, then the passes increase until it is slow enough`() {
        // Given
        val clock = clock(800, 800, 400, 599, 600)

        // When
        val calibrated = derive(clock)

        // Then: 3 passes, then 6, then 9.
        assertEquals(9, calibrated.passes)
        assertEquals(5, clock.measurementCount)
    }

    @Test
    fun `given a key that is always too fast, when deriving it, then it stops after five attempts`() {
        // Given
        val clock = clock(800, 800, *IntArray(10) { 590 })

        // When
        derive(clock)

        // Then
        assertEquals(2 + 5, clock.measurementCount)
    }

    @Test
    fun `given a calibrated key, when deriving it again with its passes, then it is the same`() {
        // Given
        val calibrated = derive(clock(400, 400, 800))

        // When
        val again = VaultKey.derive(TestVault.libsodium, TestVault.PASSPHRASE_A, salt, calibrated.passes).value()

        // Then
        assertArrayEquals(calibrated.key.keyCheck, again.keyCheck)
    }

    private fun derive(clock: Clock) = KeyCalibration(clock, TestVault.libsodium).deriveNewKey(TestVault.PASSPHRASE_A, salt).value()

    private fun clock(vararg milliseconds: Int) = FakeClock(milliseconds.map { it.milliseconds })
}
