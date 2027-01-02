package com.estebancoloradogonzalez.whitelightpassmobile.screens.access

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.estebancoloradogonzalez.whitelightpassmobile.R

/** Shows the warnings, each one in its paragraph, until the user accepts or cancels. */
@Composable
fun WarningDialog(
    title: String,
    warnings: List<String>,
    onAccept: () -> Unit,
    onCancel: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { warnings.forEach { Text(it) } }
        },
        confirmButton = { TextButton(onClick = onAccept) { Text(stringResource(R.string.warnings_accept)) } },
        dismissButton = { TextButton(onClick = onCancel) { Text(stringResource(R.string.warnings_cancel)) } },
    )
}
