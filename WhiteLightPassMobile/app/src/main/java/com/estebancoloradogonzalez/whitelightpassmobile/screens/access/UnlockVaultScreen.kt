package com.estebancoloradogonzalez.whitelightpassmobile.screens.access

import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import com.estebancoloradogonzalez.whitelightpassmobile.R
import com.estebancoloradogonzalez.whitelightpassmobile.screens.ScreenLayout

private val passphraseTexts =
    PassphraseFieldTexts(R.string.passphrase, R.string.passphrase_show, R.string.passphrase_hide)

@Composable
fun UnlockVaultScreen(viewModel: UnlockVaultViewModel) {
    UnlockVaultContent(viewModel.uiState, viewModel::changePassphrase, viewModel::unlock)
}

@Composable
fun UnlockVaultContent(
    uiState: UnlockVaultUiState,
    onPassphraseChange: (String) -> Unit,
    onUnlock: () -> Unit,
) {
    ScreenLayout(stringResource(R.string.unlock_title)) {
        if (!uiState.isCopyTampered) {
            val focus = remember { FocusRequester() }
            PassphraseField(
                value = uiState.passphrase,
                onValueChange = onPassphraseChange,
                texts = passphraseTexts,
                error = uiState.passphraseError,
                isEnabled = !uiState.isWorking,
                imeAction = ImeAction.Done,
                modifier = Modifier.focusRequester(focus),
                onDone = onUnlock,
            )
            // Ready to write at the beginning and after each attempt, which takes the focus away.
            LaunchedEffect(uiState.isWorking) { if (!uiState.isWorking) focus.requestFocus() }
        }
        StatusMessage(uiState.errorMessage, isError = true)
        StatusMessage(if (uiState.isWorking) stringResource(R.string.unlock_working) else "", isError = false)
        if (!uiState.isCopyTampered) {
            Button(onClick = onUnlock, enabled = !uiState.isWorking) { Text(stringResource(R.string.unlock_action)) }
        }
    }
}
