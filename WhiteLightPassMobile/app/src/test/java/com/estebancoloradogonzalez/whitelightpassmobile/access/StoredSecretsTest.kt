package com.estebancoloradogonzalez.whitelightpassmobile.access

import com.estebancoloradogonzalez.whitelightpassmobile.AccessState
import com.estebancoloradogonzalez.whitelightpassmobile.storage.FileDeviceStorage
import com.estebancoloradogonzalez.whitelightpassmobile.value
import com.estebancoloradogonzalez.whitelightpassmobile.vaultfile.TestVault
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class StoredSecretsTest {
    @get:Rule
    val temporary = TemporaryFolder()

    // US-001 QA-16
    @Test
    fun `given a vault that was used, when searching what was saved, then nothing can be read`() =
        runTest {
            // Given
            val creator = newAccess()
            creator.create(TestVault.PASSPHRASE_A, acceptsNoRecovery = true).value()
            creator.lock()
            val opener = newAccess()
            opener.unlock(TestVault.PASSPHRASE_B)
            assertEquals(AccessState.OPEN, opener.unlock(TestVault.PASSPHRASE_A).value())
            opener.lock()

            // When
            val files =
                temporary.root
                    .walk()
                    .filter { it.isFile }
                    .toList()

            // Then
            assertEquals(2, files.size)
            // If the search did not find what is there, not finding the secrets would prove nothing.
            assertTrue(files.any { contains(it.readBytes(), "WLPVAULT", Charsets.UTF_8) })
            val secrets = listOf(TestVault.PASSPHRASE_A, TestVault.PASSPHRASE_B, "changes", "CREATE", "padding")
            files.forEach { file ->
                val content = file.readBytes()
                secrets.forEach { secret ->
                    listOf(Charsets.UTF_8, Charsets.UTF_16LE, Charsets.UTF_16BE).forEach {
                        assertFalse("$secret in ${file.name}", contains(content, secret, it))
                    }
                }
            }
        }

    private fun newAccess() = Access(FileDeviceStorage(temporary.root), FakeClock(), TestVault.libsodium)

    private fun contains(
        content: ByteArray,
        text: String,
        charset: java.nio.charset.Charset,
    ) = String(text.toByteArray(charset), Charsets.ISO_8859_1) in String(content, Charsets.ISO_8859_1)
}
