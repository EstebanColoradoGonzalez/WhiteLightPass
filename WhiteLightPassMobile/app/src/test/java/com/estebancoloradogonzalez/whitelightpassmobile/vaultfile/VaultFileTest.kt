package com.estebancoloradogonzalez.whitelightpassmobile.vaultfile

import com.estebancoloradogonzalez.whitelightpassmobile.ErrorCode
import com.estebancoloradogonzalez.whitelightpassmobile.Result
import com.estebancoloradogonzalez.whitelightpassmobile.error
import com.estebancoloradogonzalez.whitelightpassmobile.history.Change
import com.estebancoloradogonzalez.whitelightpassmobile.history.ChangeType
import com.estebancoloradogonzalez.whitelightpassmobile.history.Field
import com.estebancoloradogonzalez.whitelightpassmobile.history.FieldValue
import com.estebancoloradogonzalez.whitelightpassmobile.history.History
import com.estebancoloradogonzalez.whitelightpassmobile.value
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.UUID

private const val ONE_MEBIBYTE = 1_048_576
private const val CHANGE_ID = "3f0c2a51-7c1e-4d6b-9a37-5b1d2e8f4c60"
private const val VALID_CHANGE =
    """{"id":"$CHANGE_ID","type":"CREATE","credentialId":"$CHANGE_ID","groupId":null,"timestamp":1,"previousChangeIds":[],"values":[{"field":"TITLE","content":"x"}],"erasedValues":[]}"""

class VaultFileTest {
    private val vaultFile = TestVault.vaultFile

    // US-001 QA-17
    @Test
    fun `given an empty vault, when writing it, then it takes exactly one mebibyte`() {
        listOf("a", TestVault.PASSPHRASE_A).forEach {
            // Given, When
            val copy = TestVault.copy(it)

            // Then
            assertEquals(ONE_MEBIBYTE, copy.size)
        }
    }

    // US-001 QA-17
    @Test
    fun `given a history at the limit of a step, when writing it, then it only grows if it does not fit`() {
        mapOf(0 to ONE_MEBIBYTE, 1 to 2 * ONE_MEBIBYTE).forEach { (extraCharacters, expectedSize) ->
            // Given
            val fixedSize = 133 + 48 + """{"changes":[$VALID_CHANGE],"padding":""}""".length - 1
            val history = historyWith("x".repeat(ONE_MEBIBYTE - fixedSize + extraCharacters))

            // When
            val copy = TestVault.copy(history = history)

            // Then
            assertEquals(expectedSize, copy.size)
            vaultFile.open(copy, TestVault.PASSPHRASE_A).value().use {
                assertEquals(history.changes, it.history.changes)
            }
        }
    }

    // US-001 QA-14
    @Test
    fun `given a copy, when the accent is written in another way, then it opens`() {
        val accents = listOf(TestVault.PASSPHRASE_A, TestVault.PASSPHRASE_A_WITH_SEPARATE_ACCENT)
        listOf(accents, accents.reversed()).forEach { (creates, opens) ->
            // Given
            val copy = TestVault.copy(creates)

            // When
            val result = vaultFile.open(copy, opens)

            // Then
            result.value().close()
        }
    }

    @Test
    fun `given a passphrase with half a character, when deriving the key, then it counts as U+FFFD`() {
        listOf("a\uD83Db" to "a\uFFFDb", "\uDC0E" to "\uFFFD", "a\uD83D" to "a\uFFFD").forEach { (broken, replaced) ->
            // Given, When
            val keyCheck = TestVault.key(broken).use { it.keyCheck }

            // Then
            assertArrayEquals(TestVault.key(replaced).use { it.keyCheck }, keyCheck)
        }
    }

    @Test
    fun `given a header with passes at the limit, when inspecting it, then it is valid`() {
        listOf(VaultKey.MIN_KEY_PASSES, VaultKey.MAX_KEY_PASSES).forEach { keyPasses ->
            // Given
            val copy = TestVault.key().use { vaultFile.write(TestVault.header(it, keyPasses), it, History.EMPTY) }

            // When
            val result = vaultFile.inspect(copy)

            // Then
            assertEquals(keyPasses, result.value().keyPasses)
        }
    }

    @Test
    fun `given a file of another size, when inspecting it, then it is tampered`() {
        val sizes = listOf(0, 100, ONE_MEBIBYTE - 1, ONE_MEBIBYTE + 1, 3 * ONE_MEBIBYTE, ONE_MEBIBYTE / 2)
        sizes.forEach {
            // Given
            val copy = TestVault.copy().copyOf(it)

            // When
            val result = vaultFile.inspect(copy)

            // Then
            assertEquals(ErrorCode.TAMPERED_COPY, result.error()?.code)
        }
    }

    @Test
    fun `given previous files that do not fit in the copy, when inspecting it, then it is tampered`() {
        // Given: 65,535 files of 65,535 bytes each.
        val altered = TestVault.alter(TestVault.copy(), 131, ByteArray(4) { -1 }, recalculateChecksum = true)

        // When
        val result = vaultFile.inspect(altered)

        // Then
        assertEquals(ErrorCode.TAMPERED_COPY, result.error()?.code)
    }

    @Test
    fun `given content that is not the one of the format, when reading it, then it is rejected`() {
        val contents =
            listOf(
                """{"changes":[],"padding":"01"}""",
                """{"changes":[],"padding":0}""",
                """{"changes":[]}""",
                """{"changes":[],"padding":"","other":1}""",
                """{"changes":[],"changes":[],"padding":""}""",
                """{"changes":null,"padding":""}""",
                """{"changes":[],"padding":""}x""",
                "[]",
                """{"changes":[""",
                "",
            )
        contents.forEach {
            // Given, When
            val history = ContentFormat.read(it.toByteArray())

            // Then
            assertNull(it, history)
        }
    }

    @Test
    fun `given a change with another name or value, when reading it, then it is rejected`() {
        val changes =
            listOf(
                "\"type\":\"CREATE\"" to "\"type\":\"create\"",
                "\"type\":\"CREATE\"" to "\"kind\":\"CREATE\"",
                "\"type\":\"CREATE\"" to "\"type\":\"CREATE\",\"type\":\"CREATE\"",
                "\"field\":\"TITLE\"" to "\"field\":\"Title\"",
                "\"content\":\"x\"" to "\"content\":null",
                "\"content\":\"x\"" to "\"content\":1",
                "\"timestamp\":1" to "\"timestamp\":\"1\"",
                "\"timestamp\":1" to "\"timestamp\":1.5",
                "\"groupId\":null," to "",
                "\"groupId\":null" to "\"groupId\":\"\"",
                "\"id\":\"3f0c" to "\"id\":\"3F0C",
            )
        val json = """{"changes":[$VALID_CHANGE],"padding":"00"}"""
        assertNotNull(ContentFormat.read(json.toByteArray()))
        changes.forEach { (valid, broken) ->
            // Given
            val changed = json.replaceFirst(valid, broken)

            // When
            val history = ContentFormat.read(changed.toByteArray())

            // Then
            assertNull(broken, history)
        }
    }

    // EST-30
    @Test
    fun `given types that hold secrets, when they become text, then the secret is not shown`() {
        // Given
        val secret = "secreto-inventado"
        val history = historyWith(secret)
        val key = TestVault.key()
        val vault = OpenedVault(TestVault.header(key), key, history)
        val change = history.changes.first()
        val holders = listOf(history, change, change.values.first(), key, vault, Result.Success(history))

        // When
        val text = holders.joinToString("\n")

        // Then
        assertFalse(secret in text)
        key.close()
    }

    private fun historyWith(title: String): History {
        val id = UUID.fromString(CHANGE_ID)
        val values = listOf(FieldValue(Field.TITLE, title))
        return History(listOf(Change(id, ChangeType.CREATE, id, null, 1, emptyList(), values, emptyList())))
    }
}
