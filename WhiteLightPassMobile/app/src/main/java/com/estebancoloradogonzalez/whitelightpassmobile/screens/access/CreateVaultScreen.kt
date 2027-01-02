package com.estebancoloradogonzalez.whitelightpassmobile.screens.access

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.estebancoloradogonzalez.whitelightpassmobile.R
import com.estebancoloradogonzalez.whitelightpassmobile.screens.ScreenLayout

private val passphraseTexts =
    PassphraseFieldTexts(R.string.passphrase, R.string.passphrase_show, R.string.passphrase_hide)

private val repetitionTexts =
    PassphraseFieldTexts(R.string.repetition, R.string.repetition_show, R.string.repetition_hide)

/** What the user can do in the creation. */
class CreateVaultActions(
    val onPassphraseChange: (String) -> Unit,
    val onRepetitionChange: (String) -> Unit,
    val onCreate: () -> Unit,
    val onAcceptWarnings: () -> Unit,
    val onCancelWarnings: () -> Unit,
    val onBack: () -> Unit,
)

@Composable
fun CreateVaultScreen(
    viewModel: CreateVaultViewModel,
    onBack: () -> Unit,
) {
    CreateVaultContent(
        viewModel.uiState,
        CreateVaultActions(
            onPassphraseChange = viewModel::changePassphrase,
            onRepetitionChange = viewModel::changeRepetition,
            onCreate = viewModel::create,
            onAcceptWarnings = viewModel::acceptWarnings,
            onCancelWarnings = viewModel::cancelWarnings,
            onBack = onBack,
        ),
    )
}

@Composable
fun CreateVaultContent(
    uiState: CreateVaultUiState,
    actions: CreateVaultActions,
) {
    // While it creates, the back button of the phone does nothing, like the one of the screen.
    BackHandler { if (!uiState.isWorking) actions.onBack() }
    ScreenLayout(stringResource(R.string.create_title)) {
        PassphraseField(
            value = uiState.passphrase,
            onValueChange = actions.onPassphraseChange,
            texts = passphraseTexts,
            error = uiState.passphraseError,
            isEnabled = !uiState.isWorking,
            imeAction = ImeAction.Next,
        )
        PassphraseField(
            value = uiState.repetition,
            onValueChange = actions.onRepetitionChange,
            texts = repetitionTexts,
            error = if (uiState.isRepetitionDifferent) stringResource(R.string.repetition_different) else "",
            isEnabled = !uiState.isWorking,
            imeAction = ImeAction.Done,
            onDone = actions.onCreate,
        )
        StatusMessage(uiState.errorMessage, isError = true)
        StatusMessage(if (uiState.isWorking) stringResource(R.string.create_working) else "", isError = false)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = actions.onCreate, enabled = !uiState.isWorking) {
                Text(stringResource(R.string.create_action))
            }
            TextButton(onClick = actions.onBack, enabled = !uiState.isWorking) {
                Text(stringResource(R.string.create_back))
            }
        }
    }
    if (uiState.warnings.isNotEmpty()) {
        WarningDialog(
            title = stringResource(R.string.create_warnings_title),
            warnings = uiState.warnings,
            onAccept = actions.onAcceptWarnings,
            onCancel = actions.onCancelWarnings,
        )
    }
}
