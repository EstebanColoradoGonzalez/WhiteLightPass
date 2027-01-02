package com.estebancoloradogonzalez.whitelightpassmobile.vaultfile

import com.estebancoloradogonzalez.whitelightpassmobile.ErrorCode
import com.estebancoloradogonzalez.whitelightpassmobile.ErrorMessages
import com.estebancoloradogonzalez.whitelightpassmobile.Result
import com.estebancoloradogonzalez.whitelightpassmobile.error
import com.estebancoloradogonzalez.whitelightpassmobile.value
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private const val CONTENT_END_SIZE = 48
private const val CHECKSUM_SIZE = 32
private const val FIRST_PREVIOUS_FILE_ID_POSITION = 133

/** Goes through every folder of shared-test-cases/vault-file (EST-36). */
class SharedVaultCasesTest {
    private val cases = SharedVaultCase.all()
    private val vaultFile = TestVault.vaultFile

    // US-001 QA-20
    @Test
    fun `given the shared folder, when listing it, then the case with every name is there`() {
        // Given, When
        val names = cases.map { it.name }

        // Then
        assertTrue("all-names" in names)
    }

    // US-001 QA-14, QA-20
    @Test
    fun `given a shared copy, when opening it with its passphrases, then it has the expected data`() {
        // Given
        forEachPassphrase({ it.opensWith }) { case, passphrase ->
            // When
            val vault = vaultFile.open(case.copy, passphrase).value()

            // Then
            vault.use {
                assertHeader(case.header, it.header)
                assertEquals(
                    case.changes.toString(),
                    contentOf(case.copy, it.header, passphrase).getValue("changes").toString(),
                )
            }
        }
    }

    // US-001 QA-08, QA-20
    @Test
    fun `given a shared copy, when opening it with other passphrases, then they are incorrect`() {
        // Given
        forEachPassphrase({ it.doesNotOpenWith }) { case, passphrase ->
            // When
            val result = vaultFile.open(case.copy, passphrase)

            // Then
            assertEquals(ErrorCode.INCORRECT_UNLOCK, result.error()?.code)
        }
    }

    // EST-41
    @Test
    fun `given a shared copy, when writing it again, then it has the same names and values`() {
        // Given
        cases.forEach { case ->
            val passphrase = case.opensWith.first()
            vaultFile.open(case.copy, passphrase).value().use { vault ->
                // When
                val written = vaultFile.write(vault.header, vault.key, vault.history)

                // Then
                val headerSize = headerSizeOf(vault.header)
                assertEquals(case.copy.size, written.size)
                assertArrayEquals(case.copy.copyOf(headerSize), written.copyOf(headerSize))
                val content = contentOf(written, vault.header, passphrase)
                assertEquals(listOf("changes", "padding"), content.keys.toList())
                // As text, to compare also the order of the names: FORMAT.md fixes it when writing.
                assertEquals(case.changes.toString(), content.getValue("changes").toString())
            }
        }
    }

    // US-001 QA-15
    @Test
    fun `given an altered shared copy, when opening it, then it gives the expected result`() {
        // Given
        cases.forEach { case ->
            case.alterations.forEach {
                val altered = TestVault.alter(case.copy, it.position, it.value, it.recalculateChecksum)

                // When
                val result = vaultFile.open(altered, case.opensWith.first())

                // Then
                assertEquals("${case.name}, ${it.name}", it.expected, nameOf(result))
            }
        }
    }

    private fun forEachPassphrase(
        passphrases: (SharedVaultCase) -> List<String>,
        check: (SharedVaultCase, String) -> Unit,
    ) = cases.forEach { case -> passphrases(case).forEach { check(case, it) } }

    private fun nameOf(result: Result<OpenedVault>): String {
        val error = result.error()
        return when {
            error == null -> "OPEN"
            error.code == ErrorCode.TAMPERED_COPY -> "TAMPERED"
            error.code == ErrorCode.INCORRECT_UNLOCK -> "WRONG_PASSPHRASE"
            error.details == listOf(ErrorMessages.NEWER_APP_NEEDED) -> "NEEDS_NEWER_APP"
            else -> error.toString()
        }
    }

    private fun assertHeader(
        expected: JsonObject,
        header: VaultHeader,
    ) {
        val actual =
            mapOf(
                "vaultId" to header.vaultId.toString(),
                "requiresKeyFile" to header.requiresKeyFile.toString(),
                "protectionLevel" to header.protectionLevel.toString(),
                "protectionId" to header.protectionId.toString(),
                "protectionNumber" to header.protectionNumber.toString(),
                "replacedProtectionNumber" to header.replacedProtectionNumber.toString(),
                "keySalt" to header.keySalt.toHexString(),
                "keyPasses" to header.keyPasses.toString(),
                "keyCheck" to header.keyCheck.toHexString(),
                "nonce" to header.nonce.toHexString(),
            )
        actual.forEach { (name, value) -> assertEquals(name, expected.getValue(name).jsonPrimitive.content, value) }
        val expectedIds = expected.getValue("previousFileIds").jsonArray.map { it.jsonPrimitive.content }
        assertEquals(expectedIds, header.previousFileIds)
    }

    // Decrypts on its own, so the names are compared as they are in the copy and not as the application reads them.
    private fun contentOf(
        copy: ByteArray,
        header: VaultHeader,
        passphrase: String,
    ): JsonObject {
        val libsodium = TestVault.libsodium
        val normalized = java.text.Normalizer.normalize(passphrase, java.text.Normalizer.Form.NFC)
        val accessKey = checkNotNull(libsodium.argon2id(normalized.toByteArray(), header.keySalt, header.keyPasses))
        val key = libsodium.blake2b("WhiteLightPass/v1/encryption-key".toByteArray(), accessKey)
        val headerSize = headerSizeOf(header)
        val encrypted = copy.copyOfRange(headerSize, copy.size - CHECKSUM_SIZE)
        val content = checkNotNull(libsodium.decrypt(encrypted, copy.copyOf(headerSize), header.nonce, key))
        assertEquals(copy.size - headerSize - CONTENT_END_SIZE, content.size)
        return Json.parseToJsonElement(content.decodeToString()).jsonObject
    }

    private fun headerSizeOf(header: VaultHeader) = FIRST_PREVIOUS_FILE_ID_POSITION + header.previousFileIds.sumOf { 2 + it.toByteArray().size }
}
