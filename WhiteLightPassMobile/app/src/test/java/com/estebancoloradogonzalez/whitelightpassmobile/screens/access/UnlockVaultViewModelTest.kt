package com.estebancoloradogonzalez.whitelightpassmobile.screens.access

import com.estebancoloradogonzalez.whitelightpassmobile.AccessState
import com.estebancoloradogonzalez.whitelightpassmobile.access.Access
import com.estebancoloradogonzalez.whitelightpassmobile.access.FakeClock
import com.estebancoloradogonzalez.whitelightpassmobile.device.Device
import com.estebancoloradogonzalez.whitelightpassmobile.screens.MainDispatcherRule
import com.estebancoloradogonzalez.whitelightpassmobile.storage.InMemoryDeviceStorage
import com.estebancoloradogonzalez.whitelightpassmobile.vaultfile.TestVault
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

private const val TAMPERED_MESSAGE =
    "La copia de la bóveda está alterada o dañada. No se puede abrir y no se ha modificado."

class UnlockVaultViewModelTest {
    @get:Rule
    val dispatchers = MainDispatcherRule()

    private val storage = InMemoryDeviceStorage().apply { vaultCopy = TestVault.copy() }
    private lateinit var access: Access
    private lateinit var screen: UnlockVaultViewModel

    @Before
    fun start() {
        access = Access(storage, FakeClock(), TestVault.libsodium, dispatchers.work)
        screen = UnlockVaultViewModel(access, Device(access, storage))
    }

    // US-001 QA-07
    @Test
    fun `given the right passphrase, when unlocking, then it says that it works and ignores another press`() {
        // Given
        screen.changePassphrase(TestVault.PASSPHRASE_A)

        // When
        screen.unlock()
        val whileWorking = screen.uiState
        screen.unlock()
        val afterSecondPress = screen.uiState
        dispatchers.finishWork()

        // Then
        assertTrue(whileWorking.isWorking)
        assertEquals(whileWorking, afterSecondPress)
        assertEquals(UnlockVaultUiState(), screen.uiState)
        assertEquals(AccessState.OPEN, access.state.value)
    }

    // US-001 QA-08
    @Test
    fun `given another passphrase, when unlocking, then it says so`() = assertIncorrect("Siete faros miran al norte")

    // US-001 QA-08
    @Test
    fun `given another capital letter, when unlocking, then it says so`() = assertIncorrect("canción verde bajo la lluvia 27")

    // US-001 QA-08
    @Test
    fun `given a missing accent, when unlocking, then it says so`() = assertIncorrect("Cancion verde bajo la lluvia 27")

    // US-001 QA-08
    @Test
    fun `given one more space, when unlocking, then it says so`() = assertIncorrect("Canción verde bajo la lluvia 27 ")

    // US-001 QA-08
    @Test
    fun `given a missing last character, when unlocking, then it says so`() = assertIncorrect("Canción verde bajo la lluvia 2")

    // US-001 QA-08
    @Test
    fun `given an empty field after an error, when unlocking, then it asks for the passphrase`() {
        // Given
        unlock(TestVault.PASSPHRASE_B)

        // When
        screen.unlock()
        dispatchers.finishWork()

        // Then
        assertEquals(UnlockVaultUiState(passphraseError = "Falta la frase maestra"), screen.uiState)
    }

    // US-001 QA-15
    @Test
    fun `given a tampered copy, when unlocking, then it says so and asks for nothing also after a restart`() {
        // Given
        val copy = checkNotNull(storage.vaultCopy)
        copy[500_000] = (copy[500_000].toInt() xor 1).toByte()
        val askedBefore = !screen.uiState.isCopyTampered

        // When
        unlock(TestVault.PASSPHRASE_A)

        // Then
        val tampered = UnlockVaultUiState(errorMessage = TAMPERED_MESSAGE, isCopyTampered = true)
        assertTrue(askedBefore)
        assertEquals(tampered, screen.uiState)
        start()
        assertEquals(tampered, screen.uiState)
    }

    @Test
    fun `given a device that does not let read, when unlocking, then the message has its detail`() {
        // Given
        storage.failsToRead = true

        // When
        unlock(TestVault.PASSPHRASE_A)

        // Then
        assertEquals(
            "Esta acción no se puede hacer ahora. El dispositivo no dejó leer la copia de la bóveda. Vuelve a intentarlo.",
            screen.uiState.errorMessage,
        )
        assertFalse(screen.uiState.isCopyTampered)
    }

    @Test
    fun `given a copy of a newer version, when unlocking, then it asks to update`() {
        // Given
        storage.vaultCopy = TestVault.alter(TestVault.copy(), 8, byteArrayOf(0, 2), recalculateChecksum = true)

        // When
        unlock(TestVault.PASSPHRASE_A)

        // Then
        assertEquals(
            "Esta acción no se puede hacer ahora. Esta copia de la bóveda necesita una versión más nueva de WhiteLightPass. Actualízalo para abrirla.",
            screen.uiState.errorMessage,
        )
    }

    // EST-30
    @Test
    fun `given the passphrase, when the state becomes text, then it is not shown`() {
        // Given
        screen.changePassphrase(TestVault.PASSPHRASE_A)

        // When
        val text = screen.uiState.toString()

        // Then
        assertFalse(TestVault.PASSPHRASE_A in text)
    }

    private fun unlock(passphrase: String) {
        screen.changePassphrase(passphrase)
        screen.unlock()
        dispatchers.finishWork()
    }

    private fun assertIncorrect(passphrase: String) {
        // Given, When
        unlock(passphrase)

        // Then
        assertEquals(
            UnlockVaultUiState(errorMessage = "La frase maestra no es correcta. Vuelve a intentarlo."),
            screen.uiState,
        )
        assertEquals(AccessState.LOCKED, access.state.value)
    }
}
