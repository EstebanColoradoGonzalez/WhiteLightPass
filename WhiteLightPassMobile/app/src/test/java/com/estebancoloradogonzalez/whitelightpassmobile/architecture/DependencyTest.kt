package com.estebancoloradogonzalez.whitelightpassmobile.architecture

import com.estebancoloradogonzalez.whitelightpassmobile.SourceTree
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

private const val ROOT = "com.estebancoloradogonzalez.whitelightpassmobile"

class DependencyTest {
    // US-001 QA-18: no component that is already built uses the network.
    @Test
    fun `given the code of the application, when reading its imports, then every folder uses only what it may`() {
        // Given
        val files = sourceFiles()

        // When
        val broken = files.flatMap { DependencyRules.check(folderOf(it), it.nameWithoutExtension, it.readText()) }

        // Then
        assertTrue(files.isNotEmpty())
        assertEquals(emptyList<String>(), broken)
    }

    @Test
    fun `given the folders of the application, when listing them, then each one is a component of the blueprint`() {
        // Given, When
        val unknown = sourceFiles().map(::folderOf).filterNot(DependencyRules::isKnownFolder)

        // Then
        assertEquals(emptyList<String>(), unknown)
    }

    @Test
    fun `given a forbidden use, when checking it, then its rule is reported`() {
        // Given
        val forbidden =
            listOf(
                Triple("history", "import $ROOT.storage.DeviceStorage", "EST-15"),
                Triple("screens", "import $ROOT.vaultfile.VaultFile", "EST-15"),
                Triple("screens", "import $ROOT.composition.AppComposition", "EST-15"),
                Triple("access", "import java.net.URL", "EST-17"),
                Triple("access", "import java.io.File", "EST-17"),
                Triple("screens", "import android.content.ClipboardManager", "EST-17"),
                Triple("vaultfile", "val now = System.nanoTime()", "EST-18"),
                Triple("history", "val clock: Clock", "EST-18"),
                Triple("history", "import android.os.Build", "EST-19"),
                Triple("storage", "import androidx.compose.runtime.State", "EST-19"),
                Triple("screens", "val x = rememberSaveable { 1 }", "EST-25"),
                Triple("screens", "GlobalScope.launch { }", "EST-26"),
                Triple("access", "import android.util.Log", "EST-30"),
                Triple("access", "println(x)", "EST-30"),
                Triple("access", "import com.goterl.lazysodium.Sodium", "EST-31"),
                Triple("vaultfile", "import java.security.MessageDigest", "EST-31"),
                Triple("access", "import kotlin.random.Random", "EST-44"),
            )

        forbidden.forEach { (folder, code, rule) ->
            // When
            val broken = DependencyRules.check(folder, "File", code)

            // Then
            assertTrue("$folder: $code gives $broken", broken.any { it.startsWith(rule) })
        }
    }

    @Test
    fun `given an allowed use, when checking it, then nothing is reported`() {
        // Given
        val allowed =
            listOf(
                "access" to "import $ROOT.vaultfile.VaultFile",
                "vaultfile" to "import com.goterl.lazysodium.Sodium",
                "storage" to "import java.io.File",
                "access" to "import java.security.SecureRandom",
                "screens" to "import $ROOT.access.Access",
                "history" to "// $ROOT.storage is not used here",
                "composition" to "import $ROOT.storage.FileDeviceStorage",
            )

        // When
        val broken = allowed.flatMap { (folder, code) -> DependencyRules.check(folder, "File", code) }

        // Then
        assertEquals(emptyList<String>(), broken)
    }

    private fun sourceFiles() =
        SourceTree.main
            .walk()
            .filter { it.extension == "kt" }
            .toList()

    private fun folderOf(file: File) =
        file
            .relativeTo(SourceTree.main)
            .invariantSeparatorsPath
            .substringBefore('/', missingDelimiterValue = "")
}
