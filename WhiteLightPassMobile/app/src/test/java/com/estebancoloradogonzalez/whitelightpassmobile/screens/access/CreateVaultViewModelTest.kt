package com.estebancoloradogonzalez.whitelightpassmobile.screens.access

import com.estebancoloradogonzalez.whitelightpassmobile.AccessState
import com.estebancoloradogonzalez.whitelightpassmobile.access.Access
import com.estebancoloradogonzalez.whitelightpassmobile.access.FakeClock
import com.estebancoloradogonzalez.whitelightpassmobile.screens.MainDispatcherRule
import com.estebancoloradogonzalez.whitelightpassmobile.storage.InMemoryDeviceStorage
import com.estebancoloradogonzalez.whitelightpassmobile.vaultfile.TestVault
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

private const val DIFFERENT = "No coinciden"

class CreateVaultViewModelTest {
    @get:Rule
    val dispatchers = MainDispatcherRule()

    private val storage = InMemoryDeviceStorage()
    private lateinit var access: Access
    private lateinit var screen: CreateVaultViewModel

    @Before
    fun setUp() {
        access = Access(storage, FakeClock(), TestVault.libsodium, dispatchers.work)
        screen = CreateVaultViewModel(access)
    }

    // US-001 QA-01
    @Test
    fun `given two equal passphrases, when accepting the warnings, then the vault is open`() {
        // Given
        write(TestVault.PASSPHRASE_A, TestVault.PASSPHRASE_A)

        // When
        create()
        val warnings = screen.uiState.warnings
        val whileAsking = access.state.value
        acceptWarnings()

        // Then
        assertEquals(
            listOf("Sin la frase maestra, nadie podrá recuperar la bóveda. No hay pistas ni otra forma de abrirla."),
            warnings,
        )
        assertEquals(AccessState.NO_VAULT, whileAsking)
        assertEquals(AccessState.OPEN, access.state.value)
        assertNotNull(storage.vaultCopy)
        assertEquals(CreateVaultUiState(), screen.uiState)
    }

    // US-001 QA-02
    @Test
    fun `given the warnings, when cancelling them, then there is no vault and the phrases stay`() {
        // Given
        write(TestVault.PASSPHRASE_A, TestVault.PASSPHRASE_A)
        create()

        // When
        screen.cancelWarnings()

        // Then
        assertEquals(emptyList<String>(), screen.uiState.warnings)
        assertEquals(TestVault.PASSPHRASE_A, screen.uiState.passphrase)
        assertEquals(AccessState.NO_VAULT, access.state.value)
        assertNull(storage.vaultCopy)
    }

    // US-001 QA-03
    @Test
    fun `given nothing, when creating, then the passphrase is missing`() = assertRejected("", "", "Falta la frase maestra")

    @Test
    fun `given only the repetition, when creating, then the passphrase is missing`() = assertRejected("", TestVault.PASSPHRASE_B, "Falta la frase maestra")

    // US-001 QA-03
    @Test
    fun `given no repetition, when creating, then they do not match`() = assertRejected(TestVault.PASSPHRASE_B, "", DIFFERENT)

    // US-001 QA-03
    @Test
    fun `given two letters in another order, when creating, then they do not match`() = assertRejected("Siete faros miran al norte", "Siete faros miran al nrote", DIFFERENT)

    // US-001 QA-03
    @Test
    fun `given another capital letter, when creating, then they do not match`() = assertRejected("Siete faros miran al norte", "siete faros miran al norte", DIFFERENT)

    // US-001 QA-03
    @Test
    fun `given one more space, when creating, then they do not match`() = assertRejected("Siete faros miran al norte", "Siete faros miran al norte ", DIFFERENT)

    @Test
    fun `given a reason next to a field, when writing in it, then it goes away`() {
        // Given
        create()
        val passphraseError = screen.uiState.passphraseError
        screen.changePassphrase("a")
        val afterWriting = screen.uiState.passphraseError
        create()
        val wasDifferent = screen.uiState.isRepetitionDifferent

        // When
        screen.changeRepetition("a")

        // Then
        assertEquals("Falta la frase maestra", passphraseError)
        assertEquals("", afterWriting)
        assertTrue(wasDifferent)
        assertFalse(screen.uiState.isRepetitionDifferent)
    }

    // US-001 QA-12
    @Test
    fun `given a device that cannot save, when creating, then it says so and can be retried`() {
        // Given
        storage.failsToSaveCopy = true
        write(TestVault.PASSPHRASE_A, TestVault.PASSPHRASE_A)
        acceptWarnings()
        val message = screen.uiState.errorMessage
        val afterFailure = access.state.value

        // When
        storage.failsToSaveCopy = false
        create()
        val messageAfterRetrying = screen.uiState.errorMessage
        acceptWarnings()

        // Then
        assertEquals(
            "La bóveda no se guardó en este dispositivo. Puede que falte espacio: libéralo y vuelve a intentarlo.",
            message,
        )
        assertEquals(AccessState.NO_VAULT, afterFailure)
        assertEquals("", messageAfterRetrying)
        assertEquals(AccessState.OPEN, access.state.value)
    }

    @Test
    fun `given a vault made meanwhile, when creating another, then it says that there is one`() =
        runTest {
            // Given
            Access(storage, FakeClock(), TestVault.libsodium).create(TestVault.PASSPHRASE_A, acceptsNoRecovery = true)
            val late = CreateVaultViewModel(Access(storage, FakeClock(), TestVault.libsodium, dispatchers.work))
            late.changePassphrase(TestVault.PASSPHRASE_B)
            late.changeRepetition(TestVault.PASSPHRASE_B)

            // When
            late.create()
            dispatchers.finishWork()

            // Then
            assertEquals("Ya hay una bóveda en este dispositivo.", late.uiState.errorMessage)
        }

    @Test
    fun `given a creation in progress, when pressing again, then the second press does nothing`() {
        // Given
        write(TestVault.PASSPHRASE_A, TestVault.PASSPHRASE_A)
        screen.acceptWarnings()
        val isWorking = screen.uiState.isWorking

        // When
        screen.create()
        dispatchers.finishWork()

        // Then
        assertTrue(isWorking)
        assertFalse(screen.uiState.isWorking)
        assertEquals(1, storage.copyWriteCount)
        assertEquals(CreateVaultUiState(), screen.uiState)
    }

    // EST-30
    @Test
    fun `given the phrases, when the state becomes text, then they are not shown`() {
        // Given
        write(TestVault.PASSPHRASE_A, TestVault.PASSPHRASE_B)

        // When
        val text = screen.uiState.toString()

        // Then
        assertFalse(TestVault.PASSPHRASE_A in text || TestVault.PASSPHRASE_B in text)
    }

    private fun write(
        passphrase: String,
        repetition: String,
    ) {
        screen.changePassphrase(passphrase)
        screen.changeRepetition(repetition)
    }

    private fun create() {
        screen.create()
        dispatchers.finishWork()
    }

    private fun acceptWarnings() {
        screen.acceptWarnings()
        dispatchers.finishWork()
    }

    private fun assertRejected(
        passphrase: String,
        repetition: String,
        reason: String,
    ) {
        // Given
        write(passphrase, repetition)

        // When
        create()

        // Then
        val expected =
            CreateVaultUiState(
                passphrase = passphrase,
                repetition = repetition,
                passphraseError = if (reason == DIFFERENT) "" else reason,
                isRepetitionDifferent = reason == DIFFERENT,
            )
        assertEquals(expected, screen.uiState)
        assertNull(storage.vaultCopy)
    }
}
