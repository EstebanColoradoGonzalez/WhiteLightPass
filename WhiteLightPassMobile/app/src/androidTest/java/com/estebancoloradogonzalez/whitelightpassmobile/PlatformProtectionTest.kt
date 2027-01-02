package com.estebancoloradogonzalez.whitelightpassmobile

import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.content.res.XmlResourceParser
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.xmlpull.v1.XmlPullParser
import java.io.File

/** What Android does on its own with the application and with what it saves. */
@RunWith(AndroidJUnit4::class)
class PlatformProtectionTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    private val app by lazy { AppDriver(compose) }

    // US-001 QA-16
    @Test
    fun given_a_vault_that_was_used_when_searching_the_private_folder_then_nothing_can_be_read() {
        // Given
        app.deleteVault()
        app.start().use { app.createVault() }
        app.start().use {
            app.unlock(PASSPHRASE_B)
            app.waitFor("La frase maestra no es correcta. Vuelve a intentarlo.")
            app.unlock(PASSPHRASE_A)
            app.waitFor(EMPTY_LIST)
        }

        // When
        val context = app.application
        val folders = listOfNotNull(context.dataDir, context.externalCacheDir, context.getExternalFilesDir(null))
        val files = folders.flatMap { folder -> folder.walk().filter { it.isFile }.toList() }

        // Then
        // If the search did not find what is there, not finding the secrets would prove nothing.
        assertTrue(files.any { contains(it, "WLPVAULT") })
        assertTrue(files.any { contains(it, "accessState") })
        listOf(PASSPHRASE_A, PASSPHRASE_B).forEach { secret ->
            files.forEach { assertFalse("$secret in $it", contains(it, secret)) }
        }
        // Code and libraries may have these words; what the application saves may not.
        val saved = context.noBackupFilesDir.listFiles().orEmpty()
        listOf("changes", "CREATE", "padding").forEach { word ->
            saved.filter { it.isFile }.forEach { assertFalse("$word in $it", contains(it, word)) }
        }
    }

    // US-001 QA-18
    @Test
    fun given_the_installed_application_when_reading_its_permissions_then_it_cannot_use_the_network() {
        // Given
        val context = app.application

        // When
        val permissions =
            context.packageManager
                .getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS)
                .requestedPermissions
                .orEmpty()

        // Then
        assertEquals(emptyList<String>(), permissions.filter { it.startsWith("android.permission.") })
    }

    // REG-02
    @Test
    fun given_the_installed_application_when_android_makes_copies_then_nothing_is_included() {
        // Given
        val context = app.application

        // When
        val allowsBackup = context.applicationInfo.flags and ApplicationInfo.FLAG_ALLOW_BACKUP
        val oldRules = excludedDomains(context.resources.getXml(R.xml.backup_rules))
        val newRules = excludedDomains(context.resources.getXml(R.xml.data_extraction_rules))

        // Then
        val everything =
            setOf("root", "file", "database", "sharedpref", "external") +
                setOf("device_root", "device_file", "device_database", "device_sharedpref")
        assertEquals(0, allowsBackup)
        assertEquals(mapOf("full-backup-content" to everything), oldRules)
        assertEquals(mapOf("cloud-backup" to everything, "device-transfer" to everything), newRules)
    }

    private fun excludedDomains(xml: XmlResourceParser): Map<String, Set<String>> {
        val domains = mutableMapOf<String, MutableSet<String>>()
        var section = ""
        while (xml.next() != XmlPullParser.END_DOCUMENT) {
            if (xml.eventType != XmlPullParser.START_TAG) continue
            if (xml.name == "exclude") {
                domains.getOrPut(section, ::mutableSetOf) += xml.getAttributeValue(null, "domain")
            } else {
                section = xml.name
            }
        }
        return domains
    }

    private fun contains(
        file: File,
        text: String,
    ): Boolean {
        val content = String(file.readBytes(), Charsets.ISO_8859_1)
        return listOf(Charsets.UTF_8, Charsets.UTF_16LE, Charsets.UTF_16BE)
            .any { String(text.toByteArray(it), Charsets.ISO_8859_1) in content }
    }
}
