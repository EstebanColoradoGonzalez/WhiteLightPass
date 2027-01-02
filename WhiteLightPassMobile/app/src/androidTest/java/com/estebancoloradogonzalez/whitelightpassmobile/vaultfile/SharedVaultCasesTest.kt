package com.estebancoloradogonzalez.whitelightpassmobile.vaultfile

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.estebancoloradogonzalez.whitelightpassmobile.ErrorCode
import com.estebancoloradogonzalez.whitelightpassmobile.ErrorMessages
import com.estebancoloradogonzalez.whitelightpassmobile.Result
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

private const val FOLDER = "vault-file"
private const val CHECKSUM_SIZE = 32

/** Opens the shared cases with the libsodium of the phone (EST-36). Those of the PC check every datum. */
@RunWith(AndroidJUnit4::class)
class SharedVaultCasesTest {
    private val assets = InstrumentationRegistry.getInstrumentation().context.assets
    private val libsodium = Libsodium.forAndroid()
    private val vaultFile = VaultFile(libsodium)
    private val cases = assets.list(FOLDER).orEmpty().filterNot { "." in it }

    // US-001 QA-14, QA-20
    @Test
    fun given_a_shared_copy_when_opening_it_then_only_its_passphrases_work() {
        // Given
        assertTrue("all-names" in cases)
        cases.forEach { case ->
            val content = contentOf(case)
            val copy = copyOf(case)
            texts(content, "opensWith").forEach { passphrase ->
                // When
                val result = vaultFile.open(copy, passphrase)

                // Then
                val vault = (result as Result.Success).value
                vault.use { assertVault(content, it) }
            }
            texts(content, "doesNotOpenWith").forEach {
                assertEquals("WRONG_PASSPHRASE", nameOf(vaultFile.open(copy, it)))
            }
        }
    }

    // US-001 QA-15
    @Test
    fun given_an_altered_shared_copy_when_opening_it_then_it_gives_the_expected_result() {
        // Given
        cases.forEach { case ->
            val content = contentOf(case)
            val copy = copyOf(case)
            content.getValue("alterations").jsonArray.map { it.jsonObject }.forEach { alteration ->
                val altered = alter(copy, alteration)

                // When
                val result = vaultFile.open(altered, texts(content, "opensWith").first())

                // Then
                assertEquals(
                    "$case, ${text(alteration, "name")}",
                    text(alteration, "expected"),
                    nameOf(result),
                )
            }
        }
    }

    private fun contentOf(case: String): JsonObject = Json.parseToJsonElement(assets.open("$FOLDER/$case/case.json").use { it.readBytes() }.decodeToString()).jsonObject

    private fun copyOf(case: String): ByteArray = assets.open("$FOLDER/$case/vault.wlp").use { it.readBytes() }

    private fun texts(
        content: JsonObject,
        name: String,
    ) = content.getValue(name).jsonArray.map { it.jsonPrimitive.content }

    private fun text(
        content: JsonObject,
        name: String,
    ) = content.getValue(name).jsonPrimitive.content

    private fun assertVault(
        content: JsonObject,
        vault: OpenedVault,
    ) {
        val changes: JsonArray = content.getValue("changes").jsonArray
        assertEquals(text(content.getValue("header").jsonObject, "vaultId"), vault.header.vaultId.toString())
        assertEquals(changes.map { text(it.jsonObject, "id") }, vault.history.changes.map { it.id.toString() })
        assertEquals(
            changes.flatMap { change ->
                change.jsonObject
                    .getValue("values")
                    .jsonArray
                    .map { text(it.jsonObject, "content") }
            },
            vault.history.changes.flatMap { change -> change.values.map { it.content } },
        )
    }

    private fun alter(
        copy: ByteArray,
        alteration: JsonObject,
    ): ByteArray {
        val altered = copy.copyOf()
        text(alteration, "value").hexToByteArray().copyInto(
            altered,
            alteration.getValue("position").jsonPrimitive.int,
        )
        if (alteration.getValue("recalculateChecksum").jsonPrimitive.boolean) {
            val end = altered.size - CHECKSUM_SIZE
            libsodium.blake2b(altered, size = end).copyInto(altered, end)
        }
        return altered
    }

    private fun nameOf(result: Result<OpenedVault>): String {
        val error = (result as? Result.Failure)?.error
        return when {
            error == null -> "OPEN"
            error.code == ErrorCode.TAMPERED_COPY -> "TAMPERED"
            error.code == ErrorCode.INCORRECT_UNLOCK -> "WRONG_PASSPHRASE"
            error.details == listOf(ErrorMessages.NEWER_APP_NEEDED) -> "NEEDS_NEWER_APP"
            else -> error.toString()
        }
    }
}
