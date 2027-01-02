package com.estebancoloradogonzalez.whitelightpassmobile.screens.access

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.estebancoloradogonzalez.whitelightpassmobile.ContractError
import com.estebancoloradogonzalez.whitelightpassmobile.ErrorCode
import com.estebancoloradogonzalez.whitelightpassmobile.Result
import com.estebancoloradogonzalez.whitelightpassmobile.access.Access
import kotlinx.coroutines.launch

/** What the creation shows. Holds secrets (EST-30). */
data class CreateVaultUiState(
    val passphrase: String = "",
    val repetition: String = "",
    val passphraseError: String = "",
    val isRepetitionDifferent: Boolean = false,
    val errorMessage: String = "",
    /** The warnings to accept before creating. They are shown while there are any. */
    val warnings: List<String> = emptyList(),
    val isWorking: Boolean = false,
) {
    override fun toString() = "CreateVaultUiState(isWorking=$isWorking)"
}

class CreateVaultViewModel(
    private val access: Access,
) : ViewModel() {
    var uiState by mutableStateOf(CreateVaultUiState())
        private set

    fun changePassphrase(passphrase: String) {
        uiState = uiState.copy(passphrase = passphrase, passphraseError = "")
    }

    fun changeRepetition(repetition: String) {
        uiState = uiState.copy(repetition = repetition, isRepetitionDifferent = false)
    }

    fun create() = create(acceptsNoRecovery = false)

    fun acceptWarnings() {
        uiState = uiState.copy(warnings = emptyList())
        create(acceptsNoRecovery = true)
    }

    fun cancelWarnings() {
        uiState = uiState.copy(warnings = emptyList())
    }

    private fun create(acceptsNoRecovery: Boolean) {
        val current = uiState
        if (current.isWorking) return
        val isRepetitionDifferent = current.passphrase.isNotEmpty() && current.passphrase != current.repetition
        uiState =
            current.copy(
                passphraseError = "",
                isRepetitionDifferent = isRepetitionDifferent,
                errorMessage = "",
                isWorking = !isRepetitionDifferent,
            )
        if (isRepetitionDifferent) return
        viewModelScope.launch {
            val result = access.create(current.passphrase, acceptsNoRecovery)
            uiState =
                when (result) {
                    // The status of the device changed, and with it the screen.
                    is Result.Success -> CreateVaultUiState()

                    is Result.Failure -> uiState.copy(isWorking = false).with(result.error)
                }
        }
    }

    private fun CreateVaultUiState.with(error: ContractError) =
        when (error.code) {
            ErrorCode.INVALID_DATA -> copy(passphraseError = error.details.joinToString(" "))
            ErrorCode.MISSING_CONFIRMATION -> copy(warnings = error.details)
            else -> copy(errorMessage = error.fullMessage)
        }
}
