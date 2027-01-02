package com.estebancoloradogonzalez.whitelightpassmobile.storage

import com.estebancoloradogonzalez.whitelightpassmobile.AccessState
import com.estebancoloradogonzalez.whitelightpassmobile.access.Access
import com.estebancoloradogonzalez.whitelightpassmobile.access.FakeClock
import com.estebancoloradogonzalez.whitelightpassmobile.value
import com.estebancoloradogonzalez.whitelightpassmobile.vaultfile.TestVault
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.rules.Timeout
import java.io.File
import java.util.concurrent.TimeUnit

private const val SAVES_BEFORE_KILL = 3

/** Another process saves new vaults without stopping, until it is killed. */
class CrashDuringSaveTest {
    @get:Rule
    val temporary = TemporaryFolder()

    // Only reached if the other process does not start, so the test fails instead of waiting for ever.
    @get:Rule
    val limit: Timeout = Timeout.seconds(60)

    // US-001 QA-19
    @Test
    fun `given a process that saves, when it is killed, then each vault is complete or is not there`() {
        listOf(0, 1, 2, 4, 6, 8, 11, 15).forEach { millisecondsAfterSave ->
            // Given
            val folder = temporary.newFolder()
            val saver = startSaver(folder)
            try {
                repeat(SAVES_BEFORE_KILL) { assertNotEquals("The process ended", -1, saver.inputStream.read()) }

                // When
                val end = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(millisecondsAfterSave.toLong())
                while (System.nanoTime() < end) {
                    // Spins to hit the moment: a wait of the system is less exact than a save.
                    Thread.yield()
                }
            } finally {
                saver.destroyForcibly().waitFor()
            }

            // Then
            val devices = folder.listFiles { file -> file.isDirectory }.orEmpty()
            assertTrue(devices.size >= SAVES_BEFORE_KILL)
            devices.forEach(::assertCompleteOrAbsent)
        }
    }

    private fun startSaver(folder: File): Process {
        val java = File(System.getProperty("java.home"), "bin/java").path
        // In a file: the list of libraries is too long for the command line of Windows.
        val arguments = temporary.newFile()
        arguments.writeText("-cp\n\"${System.getProperty("java.class.path").orEmpty().replace("\\", "\\\\")}\"\n")
        return ProcessBuilder(java, "@${arguments.path}", SaverProcess::class.java.name, folder.path)
            .redirectError(temporary.newFile())
            .start()
    }

    private fun assertCompleteOrAbsent(device: File) =
        runTest {
            val access = Access(FileDeviceStorage(device), FakeClock(), TestVault.libsodium)
            if (access.state.value == AccessState.NO_VAULT) {
                assertFalse("$device was confirmed and has no vault", SaverProcess.confirmationOf(device).exists())
            } else {
                access.unlock(TestVault.PASSPHRASE_A).value()
                access.lock()
            }
        }
}
