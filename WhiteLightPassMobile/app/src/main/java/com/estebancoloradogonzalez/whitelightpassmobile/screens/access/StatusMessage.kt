package com.estebancoloradogonzalez.whitelightpassmobile.screens.access

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics

/** What is happening or what failed. Screen readers say it as soon as it appears. */
@Composable
fun StatusMessage(
    text: String,
    isError: Boolean,
) {
    if (text.isEmpty()) return
    Text(
        text,
        Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
    )
}
