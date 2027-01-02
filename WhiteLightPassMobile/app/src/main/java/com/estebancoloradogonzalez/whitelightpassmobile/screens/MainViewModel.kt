package com.estebancoloradogonzalez.whitelightpassmobile.screens

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.estebancoloradogonzalez.whitelightpassmobile.AccessState
import com.estebancoloradogonzalez.whitelightpassmobile.device.Device
import kotlinx.coroutines.launch

/** The open screens, from the first one to the one in sight. */
data class MainUiState(
    val screens: List<Screen>,
)

/** Chooses the screen from the status of the device (INT-01). */
class MainViewModel(
    private val device: Device,
) : ViewModel() {
    var uiState by mutableStateOf(MainUiState(listOf(firstScreen())))
        private set

    init {
        viewModelScope.launch {
            device.statusChanges.collect {
                val first = firstScreen()
                // What was open over the first screen stays only while the first one is the same.
                if (uiState.screens.first() != first) uiState = MainUiState(listOf(first))
            }
        }
    }

    // RES-02: a vault can only be created in a device without one.
    fun showCreateVault() {
        if (firstScreen() == Screen.WELCOME) uiState = MainUiState(listOf(Screen.WELCOME, Screen.CREATE_VAULT))
    }

    fun goBack() {
        uiState = MainUiState(listOf(firstScreen()))
    }

    private fun firstScreen() =
        when (device.getStatus().accessState) {
            AccessState.NO_VAULT -> Screen.WELCOME
            AccessState.OPEN -> Screen.CREDENTIAL_LIST
            else -> Screen.UNLOCK_VAULT
        }
}
