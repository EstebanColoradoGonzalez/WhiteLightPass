package com.estebancoloradogonzalez.whitelightpassmobile.screens.access

import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.estebancoloradogonzalez.whitelightpassmobile.R
import com.estebancoloradogonzalez.whitelightpassmobile.screens.ScreenLayout

@Composable
fun WelcomeScreen(onCreateVault: () -> Unit) {
    ScreenLayout(stringResource(R.string.app_name)) {
        Text(stringResource(R.string.welcome_description))
        Button(onClick = onCreateVault) { Text(stringResource(R.string.welcome_create_vault)) }
    }
}
