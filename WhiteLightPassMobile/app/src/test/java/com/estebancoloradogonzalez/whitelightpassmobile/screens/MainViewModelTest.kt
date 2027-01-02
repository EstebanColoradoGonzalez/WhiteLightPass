package com.estebancoloradogonzalez.whitelightpassmobile.screens

import com.estebancoloradogonzalez.whitelightpassmobile.access.Access
import com.estebancoloradogonzalez.whitelightpassmobile.access.FakeClock
import com.estebancoloradogonzalez.whitelightpassmobile.device.Device
import com.estebancoloradogonzalez.whitelightpassmobile.storage.InMemoryDeviceStorage
import com.estebancoloradogonzalez.whitelightpassmobile.vaultfile.TestVault
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class MainViewModelTest {
    @get:Rule
    val dispatchers = MainDispatcherRule()

    private val storage = InMemoryDeviceStorage()

    // US-001 QA-01
    @Test
    fun `given a device without a vault, when starting, then the welcome leads to the creation and back`() {
        // Given
        val main = MainViewModel(Device(newAccess(), storage))
        val first = main.uiState.screens

        // When
        main.showCreateVault()
        val second = main.uiState.screens
        main.goBack()

        // Then
        assertEquals(listOf(Screen.WELCOME), first)
        assertEquals(listOf(Screen.WELCOME, Screen.CREATE_VAULT), second)
        assertEquals(listOf(Screen.WELCOME), main.uiState.screens)
    }

    // US-001 QA-05
    @Test
    fun `given a device with a vault, when starting, then it asks to unlock and does not lead to the creation`() {
        // Given
        storage.vaultCopy = TestVault.copy()
        val main = MainViewModel(Device(newAccess(), storage))
        val first = main.uiState.screens

        // When
        main.showCreateVault()

        // Then
        assertEquals(listOf(Screen.UNLOCK_VAULT), first)
        assertEquals(listOf(Screen.UNLOCK_VAULT), main.uiState.screens)
    }

    // US-001 QA-05
    @Test
    fun `given an open vault, when it locks, then the list is no longer shown`() =
        runTest {
            // Given
            val access = newAccess()
            val main = MainViewModel(Device(access, storage))
            main.showCreateVault()
            access.create(TestVault.PASSPHRASE_A, acceptsNoRecovery = true)
            dispatchers.finishWork()
            val open = main.uiState.screens

            // When
            access.lock()
            dispatchers.finishWork()

            // Then
            assertEquals(listOf(Screen.CREDENTIAL_LIST), open)
            assertEquals(listOf(Screen.UNLOCK_VAULT), main.uiState.screens)
        }

    private fun newAccess() = Access(storage, FakeClock(), TestVault.libsodium, dispatchers.work)
}
