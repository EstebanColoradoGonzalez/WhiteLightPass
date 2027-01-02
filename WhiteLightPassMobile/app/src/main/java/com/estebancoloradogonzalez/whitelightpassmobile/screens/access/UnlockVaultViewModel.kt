package com.estebancoloradogonzalez.whitelightpassmobile.screens.access

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.estebancoloradogonzalez.whitelightpassmobile.AccessState
import com.estebancoloradogonzalez.whitelightpassmobile.ContractError
import com.estebancoloradogonzalez.whitelightpassmobile.ErrorCode
import com.estebancoloradogonzalez.whitelightpassmobile.ErrorMessages
import com.estebancoloradogonzalez.whitelightpassmobile.Result
import com.estebancoloradogonzalez.whitelightpassmobile.access.Access
import com.estebancoloradogonzalez.whitelightpassmobile.device.Device
import kotlinx.coroutines.launch

/** What the unlocking shows. Holds a secret (EST-30). */
data class UnlockVaultUiState(
    val passphrase: String = "",
    val passphraseError: String = "",
    val errorMessage: String = "",
    val isWorking: Boolean = false,
    /** The copy cannot be opened with any passphrase, so none is asked. US-014 replaces this. */
    val isCopyTampered: Boolean = false,
) {
    override fun toString() = "UnlockVaultUiState(isWorking=$isWorking, isCopyTampered=$isCopyTampered)"
}

class UnlockVaultViewModel(
    private val access: Access,
    device: Device,
) : ViewModel() {
    var uiState by mutableStateOf(initialState(device))
        private set

    fun changePassphrase(passphrase: String) {
        uiState = uiState.copy(passphrase = passphrase, passphraseError = "")
    }

    fun unlock() {
        val current = uiState
        if (current.isWorking || current.isCopyTampered) return
        uiState = current.copy(passphraseError = "", errorMessage = "", isWorking = true)
        viewModelScope.launch {
            val result = access.unlock(current.passphrase)
            uiState =
                when (result) {
                    // The status of the device changed, and with it the screen.
                    is Result.Success -> UnlockVaultUiState()

                    is Result.Failure -> uiState.copy(isWorking = false).with(result.error)
                }
        }
    }

    private fun initialState(device: Device) =
        if (device.getStatus().accessState == AccessState.TAMPERED_COPY) {
            UnlockVaultUiState(errorMessage = ErrorMessages.of(ErrorCode.TAMPERED_COPY), isCopyTampered = true)
        } else {
            UnlockVaultUiState()
        }

    private fun UnlockVaultUiState.with(error: ContractError) =
        when (error.code) {
            ErrorCode.INVALID_DATA -> copy(passphraseError = error.details.joinToString(" "))
            ErrorCode.INCORRECT_UNLOCK -> copy(passphrase = "", errorMessage = error.fullMessage)
            ErrorCode.TAMPERED_COPY -> copy(passphrase = "", errorMessage = error.fullMessage, isCopyTampered = true)
            else -> copy(errorMessage = error.fullMessage)
        }
}
