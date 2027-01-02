package com.estebancoloradogonzalez.whitelightpassmobile

import android.os.Bundle
import android.os.Parcel
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.AnnotatedString
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

private const val TAMPERED = "La copia de la bóveda está alterada o dañada. No se puede abrir y no se ha modificado."
private const val WARNING =
    "Sin la frase maestra, nadie podrá recuperar la bóveda. No hay pistas ni otra forma de abrirla."

@RunWith(AndroidJUnit4::class)
class AppFlowTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    private val app by lazy { AppDriver(compose) }

    @Before
    fun setUp() = app.deleteVault()

    // US-001 QA-01, QA-02
    @Test
    fun given_no_vault_when_creating_it_then_every_text_is_the_agreed_one() {
        app.start().use {
            // Given
            app.waitFor("Crear bóveda")
            app.assertVisible(
                "WhiteLightPass",
                "Guarda tus credenciales en una bóveda cifrada que solo tú puedes leer.",
            )
            app.press("Crear bóveda")
            app.assertVisible("Crear la bóveda", "Crear", "Volver")
            app.press("Crear")
            app.waitFor("Falta la frase maestra")
            app.write("Frase maestra", PASSPHRASE_A)
            app.press("Crear")
            app.waitFor("No coinciden")
            app.write("Repetir la frase maestra", PASSPHRASE_A)
            app.press("Crear")
            app.waitFor("Antes de crear la bóveda")
            app.assertVisible(WARNING, "Aceptar", "Cancelar")
            app.press("Cancelar")
            app.assertHidden("Antes de crear la bóveda")
            assertFalse(app.vaultCopy.exists())

            // When
            app.press("Crear")
            app.waitFor("Aceptar")
            app.press("Aceptar")
            app.waitFor("Creando la bóveda…")
            app.waitFor(EMPTY_LIST)

            // Then
            app.assertVisible("Credenciales")
            assertTrue(app.vaultCopy.exists())
        }
    }

    @Test
    fun given_the_creation_when_going_back_then_the_welcome_is_shown() {
        app.start().use { scenario ->
            listOf({ app.press("Volver") }, { pressBack(scenario) }).forEach { goBack ->
                // Given
                app.waitFor("Crear bóveda")
                app.press("Crear bóveda")
                app.waitFor("Crear la bóveda")

                // When
                goBack()

                // Then
                app.waitFor("Crear bóveda")
                app.assertHidden("Crear la bóveda")
            }
        }
    }

    // US-001 QA-05
    @Test
    fun given_an_open_vault_when_closing_and_starting_again_then_it_is_locked() {
        // Given
        app.start().use { app.createVault() }

        // When
        app.start().use { scenario ->
            // Then
            app.waitFor("Abrir la bóveda")
            app.assertHidden("Crear bóveda", "Credenciales", EMPTY_LIST)
            assertBackLeavesItInTheBackground(scenario)
            app.touchIcon()
            app.waitFor("Abrir la bóveda")
            app.assertHidden("Credenciales", EMPTY_LIST)
        }
    }

    // US-001 QA-06
    @Test
    fun given_an_open_vault_when_leaving_turning_and_going_back_then_it_stays_open() {
        app.start().use { scenario ->
            // Given
            app.createVault()

            // When
            scenario.moveToState(Lifecycle.State.CREATED)
            scenario.moveToState(Lifecycle.State.RESUMED)
            app.waitFor(EMPTY_LIST)
            scenario.recreate()
            app.waitFor(EMPTY_LIST)
            assertBackLeavesItInTheBackground(scenario)
            app.touchIcon()

            // Then
            app.waitFor(EMPTY_LIST)
            assertEquals(AccessState.OPEN, app.application.composition.access.state.value)
        }
    }

    // US-001 QA-07, QA-08
    @Test
    fun given_a_locked_vault_when_giving_passphrases_then_only_the_right_one_opens() {
        // Given
        app.start().use { app.createVault() }
        app.start().use {
            app.waitFor("Abrir la bóveda")
            app.press("Abrir")
            app.waitFor("Falta la frase maestra")

            // When
            app.unlock(PASSPHRASE_B)
            app.waitFor("La frase maestra no es correcta. Vuelve a intentarlo.")
            app.assertHidden(PASSPHRASE_B)
            compose.onNode(hasText("Frase maestra") and hasSetTextAction()).assertIsFocused()
            app.unlock(PASSPHRASE_A)
            app.waitFor("Comprobando la frase maestra…")

            // Then
            app.waitFor(EMPTY_LIST)
        }
    }

    // US-001 QA-15
    @Test
    fun given_a_tampered_copy_when_unlocking_then_it_says_so_and_offers_nothing() {
        // Given
        app.start().use { app.createVault() }
        val altered = app.vaultCopy.readBytes()
        altered[altered.size / 2] = (altered[altered.size / 2].toInt() xor 1).toByte()
        app.vaultCopy.writeBytes(altered)

        // When
        app.start().use {
            app.unlock(PASSPHRASE_A)
            app.waitFor(TAMPERED)
            app.assertHidden("Frase maestra", "Abrir", "Crear bóveda")
        }
        app.restartComponents()

        // Then
        app.start().use {
            app.waitFor(TAMPERED)
            app.assertHidden("Frase maestra", "Abrir", "Crear bóveda")
        }
        assertArrayEquals(altered, app.vaultCopy.readBytes())
    }

    // Blueprint 8 and ADR-011
    @Test
    fun given_a_written_passphrase_when_android_looks_at_the_screen_then_it_is_protected() {
        app.start().use { scenario ->
            // Given
            app.waitFor("Crear bóveda")
            app.press("Crear bóveda")
            val field = compose.onNode(hasText("Frase maestra") and hasSetTextAction())
            app.write("Frase maestra", PASSPHRASE_A)
            field.performClick()
            compose.waitForIdle()

            // When, Then
            field.assert(isShownAs("•".repeat(PASSPHRASE_A.length)))
            scenario.onActivity {
                assertNotEquals(0, it.window.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE)
                val keyboard = EditorInfo()
                checkNotNull(textEditorIn(it.window.decorView)).onCreateInputConnection(keyboard)
                assertNotEquals(0, keyboard.imeOptions and EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING)
            }
            compose.onNodeWithContentDescription("Ver la frase maestra").performClick()
            field.assert(isShownAs(PASSPHRASE_A))
            compose.onNodeWithContentDescription("Ocultar la frase maestra").performClick()
            field.assert(isShownAs("•".repeat(PASSPHRASE_A.length)))
            compose.onNodeWithContentDescription("Ver la repetición").assertExists()
            // The last one: after this, Android takes the screen for stopped.
            scenario.onActivity { assertFalse(PASSPHRASE_A in savedStateOf(it)) }
        }
    }

    private fun pressBack(scenario: ActivityScenario<MainActivity>) {
        scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
    }

    private fun assertBackLeavesItInTheBackground(scenario: ActivityScenario<MainActivity>) {
        pressBack(scenario)
        compose.waitUntil { scenario.state == Lifecycle.State.CREATED }
        scenario.onActivity { assertFalse(it.isFinishing) }
    }

    /** What is drawn in the field, which is not always what it holds. */
    private fun isShownAs(text: String) = SemanticsMatcher.expectValue(SemanticsProperties.EditableText, AnnotatedString(text))

    private fun textEditorIn(view: View): View? =
        when {
            view.onCheckIsTextEditor() -> view
            view is ViewGroup -> (0 until view.childCount).firstNotNullOfOrNull { textEditorIn(view.getChildAt(it)) }
            else -> null
        }

    /** What Android would write to the disk if it ended the process. Its texts are UTF-16. */
    private fun savedStateOf(activity: MainActivity): String {
        val state = Bundle()
        InstrumentationRegistry.getInstrumentation().callActivityOnSaveInstanceState(activity, state)
        val parcel = Parcel.obtain()
        try {
            parcel.writeBundle(state)
            return String(parcel.marshall(), Charsets.UTF_16LE)
        } finally {
            parcel.recycle()
        }
    }
}
