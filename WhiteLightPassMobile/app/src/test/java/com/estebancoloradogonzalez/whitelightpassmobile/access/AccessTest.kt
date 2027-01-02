package com.estebancoloradogonzalez.whitelightpassmobile.access

import com.estebancoloradogonzalez.whitelightpassmobile.AccessState
import com.estebancoloradogonzalez.whitelightpassmobile.ErrorCode
import com.estebancoloradogonzalez.whitelightpassmobile.ErrorMessages
import com.estebancoloradogonzalez.whitelightpassmobile.error
import com.estebancoloradogonzalez.whitelightpassmobile.storage.DeviceData
import com.estebancoloradogonzalez.whitelightpassmobile.storage.FileDeviceStorage
import com.estebancoloradogonzalez.whitelightpassmobile.storage.InMemoryDeviceStorage
import com.estebancoloradogonzalez.whitelightpassmobile.value
import com.estebancoloradogonzalez.whitelightpassmobile.vaultfile.TestVault
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

private const val MIDDLE_POSITION = 524_288

class AccessTest {
    @get:Rule
    val temporary = TemporaryFolder()

    private val storage = InMemoryDeviceStorage()

    @Test
    fun `given a device without a vault, when creating it, then it is saved and open`() =
        runTest {
            // Given
            val access = newAccess()

            // When
            val result = access.create(TestVault.PASSPHRASE_A, acceptsNoRecovery = true)

            // Then
            assertEquals(AccessState.OPEN, result.value())
            assertEquals(AccessState.OPEN, access.state.value)
            assertNotNull(storage.vaultCopy)
            assertEquals(DeviceData(accessState = AccessState.LOCKED), storage.deviceData)
        }

    // US-001 QA-02, QA-10: in Android, the warning about the browser does not appear.
    @Test
    fun `given a warning that was not accepted, when creating, then it is asked and nothing is saved`() =
        runTest {
            // Given
            val access = newAccess()

            // When
            val result = access.create(TestVault.PASSPHRASE_A, acceptsNoRecovery = false)

            // Then
            assertEquals(ErrorCode.MISSING_CONFIRMATION, result.error()?.code)
            assertEquals(
                listOf("Sin la frase maestra, nadie podrá recuperar la bóveda. No hay pistas ni otra forma de abrirla."),
                result.error()?.details,
            )
            assertNoVault(access)
        }

    @Test
    fun `given an empty passphrase, when creating, then it is asked before the warnings`() =
        runTest {
            // Given
            val access = newAccess()

            // When
            val result = access.create("", acceptsNoRecovery = false)

            // Then
            assertEquals(ErrorCode.INVALID_DATA, result.error()?.code)
            assertEquals(listOf("Falta la frase maestra"), result.error()?.details)
            assertNoVault(access)
        }

    // US-001 QA-04
    @Test
    fun `given one character, when creating and coming back, then it opens`() = assertOpensAfterCreating("a")

    // US-001 QA-04
    @Test
    fun `given only a space, when creating and coming back, then it opens`() = assertOpensAfterCreating(" ")

    // US-001 QA-04
    @Test
    fun `given spaces at the ends, when creating and coming back, then they count`() =
        runTest {
            // Given
            createVault("  Siete faros  ")
            val access = newAccess()

            // When
            val withoutSpaces = access.unlock("Siete faros")
            val withSpaces = access.unlock("  Siete faros  ")

            // Then
            assertEquals(ErrorCode.INCORRECT_UNLOCK, withoutSpaces.error()?.code)
            assertEquals(AccessState.OPEN, withSpaces.value())
        }

    // US-001 QA-04
    @Test
    fun `given characters of other keyboards, when creating and coming back, then it opens`() = assertOpensAfterCreating("Ñandú 🐎 çedilla")

    // US-001 QA-04
    @Test
    fun `given a thousand characters, when creating and coming back, then none is cut`() =
        runTest {
            // Given
            val passphrase = "Siete faros miran al norte ".repeat(38).take(1_000)
            createVault(passphrase)
            val access = newAccess()

            // When
            val cut = access.unlock(passphrase.dropLast(1))
            val whole = access.unlock(passphrase)

            // Then
            assertEquals(ErrorCode.INCORRECT_UNLOCK, cut.error()?.code)
            assertEquals(AccessState.OPEN, whole.value())
        }

    // US-001 QA-05
    @Test
    fun `given an open vault, when starting again, then it is locked and another cannot be created`() =
        runTest {
            // Given
            createVault()
            val copy = storage.vaultCopy

            // When
            val access = newAccess()
            val state = access.state.value
            val result = access.create(TestVault.PASSPHRASE_B, acceptsNoRecovery = true)

            // Then
            assertEquals(AccessState.LOCKED, state)
            assertEquals(ErrorCode.VAULT_ALREADY_EXISTS, result.error()?.code)
            assertArrayEquals(copy, storage.vaultCopy)
        }

    @Test
    fun `given an open vault, when locking it, then it needs the passphrase again`() =
        runTest {
            // Given
            val access = newAccess()
            access.create(TestVault.PASSPHRASE_A, acceptsNoRecovery = true)

            // When
            val locked = access.lock()
            val lockedAgain = access.lock()

            // Then
            assertEquals(AccessState.LOCKED, locked.value())
            assertEquals(AccessState.LOCKED, lockedAgain.value())
            assertEquals(ErrorCode.INCORRECT_UNLOCK, access.unlock(TestVault.PASSPHRASE_B).error()?.code)
            assertEquals(AccessState.OPEN, access.unlock(TestVault.PASSPHRASE_A).value())
        }

    @Test
    fun `given an open vault, when unlocking it again, then it answers the same`() =
        runTest {
            // Given
            val access = newAccess()
            access.create(TestVault.PASSPHRASE_A, acceptsNoRecovery = true)

            // When
            val result = access.unlock(TestVault.PASSPHRASE_B)

            // Then
            assertEquals(AccessState.OPEN, result.value())
        }

    @Test
    fun `given a device without a vault, when unlocking or locking, then the state does not allow it`() =
        runTest {
            // Given
            val access = newAccess()

            // When
            val unlocked = access.unlock(TestVault.PASSPHRASE_A)
            val locked = access.lock()

            // Then
            assertEquals(ErrorCode.STATE_NOT_ALLOWED, unlocked.error()?.code)
            assertEquals(ErrorCode.STATE_NOT_ALLOWED, locked.error()?.code)
        }

    // US-001 QA-08
    @Test
    fun `given a locked vault, when giving another passphrase, then it stays locked`() = assertIncorrect(TestVault.PASSPHRASE_B)

    // US-001 QA-08
    @Test
    fun `given a locked vault, when a capital letter changes, then it stays locked`() = assertIncorrect("canción verde bajo la lluvia 27")

    // US-001 QA-08
    @Test
    fun `given a locked vault, when an accent is missing, then it stays locked`() = assertIncorrect("Cancion verde bajo la lluvia 27")

    // US-001 QA-08
    @Test
    fun `given a locked vault, when there is one more space, then it stays locked`() = assertIncorrect("Canción verde bajo la lluvia 27 ")

    // US-001 QA-08
    @Test
    fun `given a locked vault, when the last character is missing, then it stays locked`() = assertIncorrect("Canción verde bajo la lluvia 2")

    // US-001 QA-08
    @Test
    fun `given a locked vault, when giving an empty passphrase, then it is asked and not called incorrect`() =
        runTest {
            // Given
            createVault()
            val access = newAccess()

            // When
            val result = access.unlock("")

            // Then
            assertEquals(ErrorCode.INVALID_DATA, result.error()?.code)
            assertEquals(listOf("Falta la frase maestra"), result.error()?.details)
        }

    // US-001 QA-09
    @Test
    fun `given twenty incorrect attempts, when giving the right passphrase, then it opens`() =
        runTest {
            // Given
            createVault()
            val access = newAccess()
            repeat(20) {
                assertEquals(ErrorCode.INCORRECT_UNLOCK, access.unlock(TestVault.PASSPHRASE_B).error()?.code)
            }

            // When
            val result = access.unlock(TestVault.PASSPHRASE_A)

            // Then
            assertEquals(AccessState.OPEN, result.value())
        }

    // US-001 QA-12
    @Test
    fun `given a device that cannot save, when creating, then there is no vault and it can be retried`() =
        runTest {
            listOf(true, false).forEach { failsWithTheCopy ->
                // Given
                storage.vaultCopy = null
                storage.deviceData = null
                val access = newAccess()
                storage.failsToSaveCopy = failsWithTheCopy
                storage.failsToSaveDeviceData = !failsWithTheCopy

                // When
                val failed = access.create(TestVault.PASSPHRASE_A, acceptsNoRecovery = true)

                // Then
                assertEquals(ErrorCode.NOT_SAVED, failed.error()?.code)
                assertNoVault(access)
                assertEquals(AccessState.NO_VAULT, newAccess().state.value)
                storage.failsToSaveCopy = false
                storage.failsToSaveDeviceData = false
                val retried = access.create(TestVault.PASSPHRASE_A, acceptsNoRecovery = true)
                assertEquals(AccessState.OPEN, retried.value())
            }
        }

    @Test
    fun `given settings from before, when the copy is not saved, then the device data are put back`() =
        runTest {
            // Given
            val previous = DeviceData(lockMinutes = 12)
            storage.deviceData = previous
            storage.failsToSaveCopy = true

            // When
            newAccess().create(TestVault.PASSPHRASE_A, acceptsNoRecovery = true)

            // Then
            assertEquals(previous, storage.deviceData)
        }

    // US-001 QA-14
    @Test
    fun `given a vault, when the accent is written in another way, then it opens in both directions`() =
        runTest {
            val accents = listOf(TestVault.PASSPHRASE_A, TestVault.PASSPHRASE_A_WITH_SEPARATE_ACCENT)
            listOf(accents, accents.reversed()).forEach { (creates, opens) ->
                // Given
                storage.vaultCopy = null
                createVault(creates)

                // When
                val result = newAccess().unlock(opens)

                // Then
                assertEquals(AccessState.OPEN, result.value())
            }
        }

    // US-001 QA-15, with the real storage
    @Test
    fun `given a copy with a changed byte, when unlocking it, then it is tampered also after a restart`() =
        runTest {
            // Given
            val files = FileDeviceStorage(temporary.root)
            val copy = TestVault.copy()
            val changed = byteArrayOf((copy[MIDDLE_POSITION].toInt() xor 1).toByte())
            val altered = TestVault.alter(copy, MIDDLE_POSITION, changed, recalculateChecksum = false)
            files.writeVaultCopy(altered)
            files.writeDeviceData(DeviceData(accessState = AccessState.LOCKED))
            val access = Access(files, FakeClock(), TestVault.libsodium)
            val before = access.state.value

            // When
            val result = access.unlock(TestVault.PASSPHRASE_A)

            // Then
            assertEquals(AccessState.LOCKED, before)
            assertEquals(ErrorCode.TAMPERED_COPY, result.error()?.code)
            assertEquals(AccessState.TAMPERED_COPY, access.state.value)
            val restarted = Access(files, FakeClock(), TestVault.libsodium)
            assertEquals(AccessState.TAMPERED_COPY, restarted.state.value)
            assertEquals(ErrorCode.TAMPERED_COPY, restarted.unlock(TestVault.PASSPHRASE_A).error()?.code)
            val another = restarted.create(TestVault.PASSPHRASE_A, acceptsNoRecovery = true)
            assertEquals(ErrorCode.VAULT_ALREADY_EXISTS, another.error()?.code)
            assertArrayEquals(altered, File(temporary.root, "vault.wlp").readBytes())
        }

    // Own case of the plan: whoever alters the passes does not choose how long the device works.
    @Test
    fun `given a copy that asks for 513 passes, when unlocking it, then it is tampered and not changed`() =
        runTest {
            // Given
            val altered =
                TestVault.alter(
                    TestVault.copy(),
                    TestVault.KEY_PASSES_POSITION,
                    byteArrayOf(0, 0, 2, 1),
                    recalculateChecksum = true,
                )
            storage.vaultCopy = altered
            val access = newAccess()

            // When
            val result = access.unlock(TestVault.PASSPHRASE_A)

            // Then
            assertEquals(ErrorCode.TAMPERED_COPY, result.error()?.code)
            assertEquals(AccessState.TAMPERED_COPY, access.state.value)
            assertEquals(AccessState.TAMPERED_COPY, storage.deviceData?.accessState)
            assertArrayEquals(altered, storage.vaultCopy)
        }

    // US-001 QA-15
    @Test
    fun `given a tampered copy, when it is shown, then it is already saved`() =
        runTest {
            // Given
            storage.vaultCopy = byteArrayOf(1, 2, 3)
            val access = newAccess()
            val states = mutableListOf<AccessState>()
            storage.onDeviceDataWriting = { states += access.state.value }

            // When
            access.unlock(TestVault.PASSPHRASE_A)

            // Then
            assertEquals(listOf(AccessState.LOCKED), states)
            assertEquals(AccessState.TAMPERED_COPY, access.state.value)
        }

    @Test
    fun `given a tampered copy, when the state cannot be saved, then the error is the same`() =
        runTest {
            // Given
            storage.vaultCopy = byteArrayOf(1, 2, 3)
            storage.failsToSaveDeviceData = true
            val access = newAccess()

            // When
            val result = access.unlock(TestVault.PASSPHRASE_A)

            // Then
            assertEquals(ErrorCode.TAMPERED_COPY, result.error()?.code)
            assertEquals(AccessState.TAMPERED_COPY, access.state.value)
        }

    @Test
    fun `given a copy of a newer version, when unlocking it, then it asks to update and stays locked`() =
        runTest {
            // Given
            storage.vaultCopy = TestVault.alter(TestVault.copy(), 8, byteArrayOf(0, 2), recalculateChecksum = true)
            val access = newAccess()

            // When
            val result = access.unlock(TestVault.PASSPHRASE_A)

            // Then
            assertEquals(ErrorCode.STATE_NOT_ALLOWED, result.error()?.code)
            assertEquals(listOf(ErrorMessages.NEWER_APP_NEEDED), result.error()?.details)
            assertEquals(AccessState.LOCKED, access.state.value)
            assertNull(storage.deviceData)
        }

    @Test
    fun `given a device that does not let read, when starting, then it is locked and offers no new vault`() =
        runTest {
            // Given
            storage.failsToRead = true
            val access = newAccess()

            // When
            val result = access.unlock(TestVault.PASSPHRASE_A)

            // Then
            assertEquals(AccessState.LOCKED, access.state.value)
            assertEquals(ErrorCode.STATE_NOT_ALLOWED, result.error()?.code)
            assertEquals(listOf(ErrorMessages.COPY_NOT_READABLE), result.error()?.details)
        }

    // US-001 QA-19: what a sudden end between the two writes leaves.
    @Test
    fun `given device data without a copy, when starting, then there is no vault`() {
        listOf(AccessState.LOCKED, AccessState.TAMPERED_COPY).forEach {
            // Given
            storage.deviceData = DeviceData(accessState = it)

            // When
            val access = newAccess()

            // Then
            assertEquals(AccessState.NO_VAULT, access.state.value)
        }
    }

    @Test
    fun `given a copy, when starting, then it is locked whatever the device data say`() {
        listOf(null, AccessState.NO_VAULT, AccessState.LOCKED).forEach { saved ->
            // Given
            storage.vaultCopy = byteArrayOf(1)
            storage.deviceData = saved?.let { DeviceData(accessState = it) }

            // When
            val access = newAccess()

            // Then
            assertEquals(AccessState.LOCKED, access.state.value)
        }
    }

    @Test
    fun `given two requests at once, when creating, then only one vault is made`() =
        runTest {
            // Given
            val access = newAccess()

            // When
            val results =
                List(2) { async { access.create(TestVault.PASSPHRASE_A, acceptsNoRecovery = true) } }.awaitAll()

            // Then
            assertEquals(1, results.count { it.error() == null })
            assertEquals(1, results.count { it.error()?.code == ErrorCode.VAULT_ALREADY_EXISTS })
            assertEquals(1, storage.copyWriteCount)
        }

    // US-001 QA-05: the screen that asked for it was closed while the key was calculated.
    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `given a creation in progress, when whoever asked leaves, then the vault is saved but not open`() =
        runTest {
            // Given
            lateinit var leave: () -> Unit
            val clock = FakeClock()
            val access =
                Access(
                    storage,
                    { clock.elapsed().also { leave() } },
                    TestVault.libsodium,
                    StandardTestDispatcher(testScheduler),
                )
            val request = launch { access.create(TestVault.PASSPHRASE_A, acceptsNoRecovery = true) }
            leave = request::cancel

            // When
            advanceUntilIdle()

            // Then
            assertNotNull(storage.vaultCopy)
            assertEquals(AccessState.LOCKED, access.state.value)
            assertEquals(AccessState.OPEN, access.unlock(TestVault.PASSPHRASE_A).value())
        }

    private fun newAccess() = Access(storage, FakeClock(), TestVault.libsodium)

    private suspend fun createVault(passphrase: String = TestVault.PASSPHRASE_A) {
        newAccess().create(passphrase, acceptsNoRecovery = true).value()
    }

    private fun assertOpensAfterCreating(passphrase: String) =
        runTest {
            // Given
            createVault(passphrase)

            // When
            val result = newAccess().unlock(passphrase)

            // Then
            assertEquals(AccessState.OPEN, result.value())
        }

    private fun assertIncorrect(passphrase: String) =
        runTest {
            // Given
            createVault()
            val access = newAccess()

            // When
            val result = access.unlock(passphrase)

            // Then
            assertEquals(ErrorCode.INCORRECT_UNLOCK, result.error()?.code)
            assertEquals(emptyList<String>(), result.error()?.details)
            assertEquals(AccessState.LOCKED, access.state.value)
        }

    private fun assertNoVault(access: Access) {
        assertEquals(AccessState.NO_VAULT, access.state.value)
        assertNull(storage.vaultCopy)
        assertNull(storage.deviceData)
    }
}
