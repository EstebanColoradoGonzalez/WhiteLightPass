package com.estebancoloradogonzalez.whitelightpassmobile.screens.access

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import com.estebancoloradogonzalez.whitelightpassmobile.R

/** The texts of a field: its name and what its button says, according to what is in sight. */
data class PassphraseFieldTexts(
    @param:StringRes val label: Int,
    @param:StringRes val show: Int,
    @param:StringRes val hide: Int,
)

/** Hides what is written, with a button to see it. */
@Composable
fun PassphraseField(
    value: String,
    onValueChange: (String) -> Unit,
    texts: PassphraseFieldTexts,
    error: String,
    isEnabled: Boolean,
    imeAction: ImeAction,
    modifier: Modifier = Modifier,
    onDone: () -> Unit = {},
) {
    var isVisible by remember { mutableStateOf(false) }
    WithoutKeyboardLearning {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = modifier.fillMaxWidth(),
            enabled = isEnabled,
            label = { Text(stringResource(texts.label)) },
            trailingIcon = {
                IconButton(onClick = { isVisible = !isVisible }) {
                    Icon(
                        painterResource(if (isVisible) R.drawable.ic_visibility_off else R.drawable.ic_visibility),
                        contentDescription = stringResource(if (isVisible) texts.hide else texts.show),
                    )
                }
            },
            supportingText = if (error.isEmpty()) null else ({ Text(error) }),
            isError = error.isNotEmpty(),
            visualTransformation = if (isVisible) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions =
                KeyboardOptions(
                    capitalization = KeyboardCapitalization.None,
                    autoCorrectEnabled = false,
                    keyboardType = KeyboardType.Password,
                    imeAction = imeAction,
                ),
            keyboardActions = KeyboardActions(onDone = { onDone() }),
            singleLine = true,
        )
    }
}
