package com.estebancoloradogonzalez.whitelightpassmobile.device

import com.estebancoloradogonzalez.whitelightpassmobile.AccessState
import com.estebancoloradogonzalez.whitelightpassmobile.ConnectionState
import com.estebancoloradogonzalez.whitelightpassmobile.access.Access
import com.estebancoloradogonzalez.whitelightpassmobile.access.FakeClock
import com.estebancoloradogonzalez.whitelightpassmobile.storage.DeviceData
import com.estebancoloradogonzalez.whitelightpassmobile.storage.InMemoryDeviceStorage
import com.estebancoloradogonzalez.whitelightpassmobile.vaultfile.TestVault
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.UUID

class DeviceTest {
    private val storage = InMemoryDeviceStorage()

    @Test
    fun `given a new device, when asking its status, then it has the initial data`() {
        // Given
        val device = Device(newAccess(), storage)

        // When
        val status = device.getStatus()

        // Then
        assertEquals(
            DeviceStatus(
                accessState = AccessState.NO_VAULT,
                connectionState = ConnectionState.DISCONNECTED,
                requiresKeyFile = null,
                hasUnlockChanged = false,
                pendingChangeCount = 0,
                hasClipboardToClear = false,
            ),
            status,
        )
    }

    // US-001 QA-05
    @Test
    fun `given a vault, when it opens and locks, then the status follows it`() =
        runTest {
            // Given
            val access = newAccess()
            val device = Device(access, storage)

            // When
            access.create(TestVault.PASSPHRASE_A, acceptsNoRecovery = true)
            val open = device.statusChanges.first()
            access.lock()
            val locked = device.statusChanges.first()

            // Then
            assertEquals(AccessState.OPEN, open.accessState)
            assertEquals(AccessState.LOCKED, locked.accessState)
            assertEquals(false, locked.requiresKeyFile)
        }

    @Test
    fun `given saved device data, when asking the status, then it tells them`() {
        // Given
        storage.vaultCopy = byteArrayOf(1)
        storage.deviceData =
            DeviceData(
                accessState = AccessState.TAMPERED_COPY,
                connectionState = ConnectionState.AWAITING_PROTECTION,
                unadoptedProtectionNumber = 2u,
                hasClipboardToClear = true,
                pendingChangeIds = listOf(UUID.randomUUID(), UUID.randomUUID()),
            )

        // When
        val status = Device(newAccess(), storage).getStatus()

        // Then
        assertEquals(
            DeviceStatus(
                accessState = AccessState.TAMPERED_COPY,
                connectionState = ConnectionState.AWAITING_PROTECTION,
                requiresKeyFile = null,
                hasUnlockChanged = true,
                pendingChangeCount = 2,
                hasClipboardToClear = true,
            ),
            status,
        )
    }

    private fun newAccess() = Access(storage, FakeClock(), TestVault.libsodium)
}
