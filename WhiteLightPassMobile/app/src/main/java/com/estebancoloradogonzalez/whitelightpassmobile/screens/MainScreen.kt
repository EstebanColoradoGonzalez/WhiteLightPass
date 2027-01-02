package com.estebancoloradogonzalez.whitelightpassmobile.screens

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.ui.NavDisplay
import com.estebancoloradogonzalez.whitelightpassmobile.access.Access
import com.estebancoloradogonzalez.whitelightpassmobile.device.Device
import com.estebancoloradogonzalez.whitelightpassmobile.screens.access.CreateVaultScreen
import com.estebancoloradogonzalez.whitelightpassmobile.screens.access.CreateVaultViewModel
import com.estebancoloradogonzalez.whitelightpassmobile.screens.access.UnlockVaultScreen
import com.estebancoloradogonzalez.whitelightpassmobile.screens.access.UnlockVaultViewModel
import com.estebancoloradogonzalez.whitelightpassmobile.screens.access.WelcomeScreen
import com.estebancoloradogonzalez.whitelightpassmobile.screens.credentials.CredentialListScreen

/**
 * Shows the screen that corresponds.
 *
 * @param onLeave leaves the application without closing it.
 */
@Composable
fun MainScreen(
    access: Access,
    device: Device,
    onLeave: () -> Unit,
) {
    val main = viewModel { MainViewModel(device) }
    NavDisplay(
        backStack = main.uiState.screens,
        onBack = main::goBack,
        // Only the one of the ViewModel: the one that saves the state could take a secret to the disk (ADR-011).
        entryDecorators = listOf(rememberViewModelStoreNavEntryDecorator()),
        entryProvider = { screen ->
            NavEntry(screen) {
                // Android 8 would close the application with the back button, and CA-04 does not count it as closing.
                BackHandler(enabled = screen != Screen.CREATE_VAULT, onBack = onLeave)
                when (screen) {
                    Screen.WELCOME -> {
                        WelcomeScreen(onCreateVault = main::showCreateVault)
                    }

                    Screen.CREATE_VAULT -> {
                        CreateVaultScreen(viewModel { CreateVaultViewModel(access) }, onBack = main::goBack)
                    }

                    Screen.UNLOCK_VAULT -> {
                        UnlockVaultScreen(viewModel { UnlockVaultViewModel(access, device) })
                    }

                    Screen.CREDENTIAL_LIST -> {
                        CredentialListScreen()
                    }
                }
            }
        },
    )
}
