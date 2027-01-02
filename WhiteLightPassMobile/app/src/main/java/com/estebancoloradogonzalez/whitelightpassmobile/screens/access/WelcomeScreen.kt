package com.estebancoloradogonzalez.whitelightpassmobile.screens.access

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.estebancoloradogonzalez.whitelightpassmobile.R
import com.estebancoloradogonzalez.whitelightpassmobile.screens.ScreenLayout

@Composable
fun WelcomeScreen(onCreateVault: () -> Unit) {
    ScreenLayout(stringResource(R.string.app_name), aboveTitle = { Logo() }) {
        Text(stringResource(R.string.welcome_description))
        Button(onClick = onCreateVault) { Text(stringResource(R.string.welcome_create_vault)) }
    }
}

// Without a description: it only decorates, and the title already says the name.
@Composable
private fun Logo() {
    Image(
        painter = painterResource(R.drawable.logo),
        contentDescription = null,
        modifier = Modifier.size(96.dp).clip(RoundedCornerShape(16.dp)),
    )
}
