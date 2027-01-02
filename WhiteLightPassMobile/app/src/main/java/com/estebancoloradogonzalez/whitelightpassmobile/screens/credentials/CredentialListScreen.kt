package com.estebancoloradogonzalez.whitelightpassmobile.screens.credentials

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.estebancoloradogonzalez.whitelightpassmobile.R
import com.estebancoloradogonzalez.whitelightpassmobile.screens.ScreenLayout

/** Empty until US-002. */
@Composable
fun CredentialListScreen() {
    ScreenLayout(stringResource(R.string.credentials_title)) {
        Text(stringResource(R.string.credentials_empty))
    }
}
