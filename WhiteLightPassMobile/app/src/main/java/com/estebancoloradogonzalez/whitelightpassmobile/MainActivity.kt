package com.estebancoloradogonzalez.whitelightpassmobile

import android.os.Bundle
import android.view.View
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.estebancoloradogonzalez.whitelightpassmobile.composition.WhiteLightPassApplication
import com.estebancoloradogonzalez.whitelightpassmobile.screens.MainScreen
import com.estebancoloradogonzalez.whitelightpassmobile.screens.WhiteLightPassTheme

class MainActivity : ComponentActivity() {
    private val composition get() = (application as WhiteLightPassApplication).composition

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Removing the application from the recent ones can leave its process alive, without calling
        // onDestroy. A start without a previous state is a new entry, so the vault must be closed (CA-04).
        if (savedInstanceState == null) composition.lock()

        enableEdgeToEdge()
        protectSecrets()
        setContent {
            WhiteLightPassTheme {
                MainScreen(composition.access, composition.device, onLeave = { moveTaskToBack(true) })
            }
        }
    }

    override fun onDestroy() {
        // Turning the phone also destroys the activity, but does not finish it.
        if (isFinishing) composition.lock()
        super.onDestroy()
    }

    // REG-02: neither a capture nor another application keeps what is on the screen.
    private fun protectSecrets() {
        window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
        // Otherwise the password manager of the phone would offer to save the master passphrase.
        window.decorView.importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
    }
}
