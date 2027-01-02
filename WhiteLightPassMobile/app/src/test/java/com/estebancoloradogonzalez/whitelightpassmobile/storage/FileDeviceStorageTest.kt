package com.estebancoloradogonzalez.whitelightpassmobile.storage

import com.estebancoloradogonzalez.whitelightpassmobile.AccessState
import com.estebancoloradogonzalez.whitelightpassmobile.ConnectionState
import com.estebancoloradogonzalez.whitelightpassmobile.ErrorCode
import com.estebancoloradogonzalez.whitelightpassmobile.ErrorMessages
import com.estebancoloradogonzalez.whitelightpassmobile.error
import com.estebancoloradogonzalez.whitelightpassmobile.value
import kotlinx.serialization.json.Json
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.util.UUID

private const val INITIAL_JSON =
    """{"accessState":"LOCKED","connectionState":"DISCONNECTED","lockMinutes":5,"clearSeconds":20,"hasClipboardToClear":false,"confirmedProtectionId":null,"confirmedProtectionNumber":null,"unadoptedProtectionNumber":null,"pendingChangeIds":[]}"""

class FileDeviceStorageTest {
    @get:Rule
    val temporary = TemporaryFolder()

    // It does not exist until something is saved, as in a new device.
    private val folder by lazy { File(temporary.root, "WhiteLightPass") }
    private val vaultFile by lazy { File(folder, "vault.wlp") }
    private val deviceFile by lazy { File(folder, "device.json") }
    private lateinit var storage: FileDeviceStorage

    @Before
    fun setUp() {
        storage = FileDeviceStorage(folder)
    }

    @Test
    fun `given a new device, when reading it, then there is nothing`() {
        // Given, When
        val hasCopy = storage.hasVaultCopy()

        // Then
        assertFalse(hasCopy.value())
        assertNull(storage.readDeviceData())
        assertEquals(ErrorCode.STATE_NOT_ALLOWED, storage.readVaultCopy().error()?.code)
        storage.deleteDeviceData().value()
    }

    @Test
    fun `given a saved copy, when saving another, then only the new one is left`() {
        // Given
        storage.writeVaultCopy(byteArrayOf(1, 2, 3))

        // When
        storage.writeVaultCopy(byteArrayOf(4, 5)).value()

        // Then
        assertTrue(storage.hasVaultCopy().value())
        assertArrayEquals(byteArrayOf(4, 5), storage.readVaultCopy().value())
        assertEquals(listOf("vault.wlp"), folder.list()?.toList())
    }

    // US-001 QA-12
    @Test
    fun `given a temporary file that cannot be written, when saving, then it fails and the first copy stays`() {
        // Given
        storage.writeVaultCopy(byteArrayOf(1, 2, 3))
        val obstacle = File(folder, "vault.wlp.tmp/obstacle")
        assertTrue(obstacle.mkdirs())

        // When
        val result = storage.writeVaultCopy(byteArrayOf(4, 5))

        // Then
        assertEquals(ErrorCode.NOT_SAVED, result.error()?.code)
        assertArrayEquals(byteArrayOf(1, 2, 3), storage.readVaultCopy().value())
    }

    // US-001 QA-12
    @Test
    fun `given a place that cannot be replaced, when saving, then it fails and leaves no temporary file`() {
        // Given
        assertTrue(File(vaultFile, "obstacle").mkdirs())

        // When
        val result = storage.writeVaultCopy(byteArrayOf(4, 5))

        // Then
        assertEquals(ErrorCode.NOT_SAVED, result.error()?.code)
        assertEquals(listOf("vault.wlp"), folder.list()?.toList())
    }

    // US-001 QA-12
    @Test
    fun `given a folder that cannot be created, when saving, then it fails and there is no copy`() {
        // Given
        folder.writeText("A file where the folder should be.")

        // When
        val result = storage.writeVaultCopy(byteArrayOf(1))

        // Then
        assertEquals(ErrorCode.NOT_SAVED, result.error()?.code)
        assertTrue(folder.isFile)
    }

    @Test
    fun `given a copy that the device does not let read, when reading it, then it says so`() {
        // Given
        assertTrue(vaultFile.mkdirs())

        // When
        val result = storage.readVaultCopy()

        // Then
        assertEquals(ErrorCode.STATE_NOT_ALLOWED, result.error()?.code)
        assertEquals(listOf(ErrorMessages.COPY_NOT_READABLE), result.error()?.details)
        assertTrue(storage.hasVaultCopy().value())
    }

    @Test
    fun `given device data, when saving them, then they are read the same`() {
        // Given
        val data =
            DeviceData(
                accessState = AccessState.TAMPERED_COPY,
                connectionState = ConnectionState.AWAITING_PROTECTION,
                lockMinutes = 30,
                clearSeconds = 10,
                hasClipboardToClear = true,
                confirmedProtectionId = UUID.randomUUID(),
                confirmedProtectionNumber = 7u,
                unadoptedProtectionNumber = UInt.MAX_VALUE,
                pendingChangeIds = listOf(UUID.randomUUID(), UUID.randomUUID()),
            )

        // When
        storage.writeDeviceData(data).value()

        // Then
        assertEquals(data, storage.readDeviceData())
    }

    // EST-42
    @Test
    fun `given the initial data, when saving them, then the file has the agreed names`() {
        // Given, When
        storage.writeDeviceData(DeviceData.INITIAL.copy(accessState = AccessState.OPEN))

        // Then
        assertEquals(INITIAL_JSON, Json.parseToJsonElement(deviceFile.readText()).toString())
    }

    @Test
    fun `given device data that are not understood, when reading them, then there are none`() {
        val contents =
            listOf(
                "",
                "{",
                "[]",
                "{}",
                INITIAL_JSON.replace("LOCKED", "OTHER"),
                INITIAL_JSON.replace("\"LOCKED\"", "1"),
                INITIAL_JSON.replace("\"lockMinutes\":5", "\"lockMinutes\":31"),
                INITIAL_JSON.replace("\"lockMinutes\":5", "\"lockMinutes\":\"5\""),
                INITIAL_JSON.replace("false", "null"),
                INITIAL_JSON.replace("[]", "[\"1\"]").replace("\"1\"", "\"x\""),
                INITIAL_JSON.replace("[]", "null"),
            )
        storage.writeDeviceData(DeviceData.INITIAL)
        contents.forEach {
            // Given
            deviceFile.writeText(it)

            // When
            val data = storage.readDeviceData()

            // Then
            assertNull(it, data)
        }
    }
}
