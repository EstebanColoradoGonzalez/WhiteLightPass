package com.estebancoloradogonzalez.whitelightpassmobile

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.waitUntilAtLeastOneExists
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import com.estebancoloradogonzalez.whitelightpassmobile.composition.AppComposition
import com.estebancoloradogonzalez.whitelightpassmobile.composition.WhiteLightPassApplication
import java.io.File

const val PASSPHRASE_A = "Canción verde bajo la lluvia 27"
const val PASSPHRASE_B = "Siete faros miran al norte"
const val EMPTY_LIST = "Todavía no hay credenciales."

/** Uses the application as a person would, with the texts that a person reads. */
@OptIn(ExperimentalTestApi::class)
class AppDriver(
    private val compose: ComposeTestRule,
) {
    val application: WhiteLightPassApplication = ApplicationProvider.getApplicationContext()
    val vaultCopy = File(application.noBackupFilesDir, "vault.wlp")

    /** Leaves the development application as just installed. */
    fun deleteVault() {
        application.noBackupFilesDir
            .listFiles()
            .orEmpty()
            .filter { it.name.startsWith("vault.wlp") || it.name.startsWith("device.json") }
            .forEach { check(it.delete()) }
        restartComponents()
    }

    /** What a new process does. */
    fun restartComponents() {
        application.composition = AppComposition(application.noBackupFilesDir)
    }

    fun start(): ActivityScenario<MainActivity> = ActivityScenario.launch(MainActivity::class.java)

    /** What touching the icon does: brings the application back if it is in the background. */
    fun touchIcon() = application.startActivity(checkNotNull(application.packageManager.getLaunchIntentForPackage(application.packageName)))

    fun write(
        field: String,
        text: String,
    ) = compose.onNode(hasText(field) and hasSetTextAction()).performTextReplacement(text)

    fun press(button: String) {
        compose.onNodeWithText(button).performClick()
    }

    fun waitFor(text: String) = compose.waitUntilAtLeastOneExists(hasText(text), WAIT_MILLISECONDS)

    fun assertVisible(vararg texts: String) = texts.forEach { compose.onNodeWithText(it).assertExists() }

    fun assertHidden(vararg texts: String) = texts.forEach { compose.onNodeWithText(it).assertDoesNotExist() }

    fun createVault() {
        waitFor("Crear bóveda")
        press("Crear bóveda")
        write("Frase maestra", PASSPHRASE_A)
        write("Repetir la frase maestra", PASSPHRASE_A)
        press("Crear")
        waitFor("Aceptar")
        press("Aceptar")
        waitFor(EMPTY_LIST)
    }

    fun unlock(passphrase: String) {
        waitFor("Abrir")
        write("Frase maestra", passphrase)
        press("Abrir")
    }

    private companion object {
        /** Only reached if something fails: an emulator takes two or three seconds. */
        const val WAIT_MILLISECONDS = 30_000L
    }
}
