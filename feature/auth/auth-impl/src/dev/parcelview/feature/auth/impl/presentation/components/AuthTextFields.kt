package dev.parcelview.feature.auth.impl.presentation.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.focus.FocusState
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import auth_impl.generated.resources.Res
import auth_impl.generated.resources.auth_email_label
import auth_impl.generated.resources.auth_password_hide
import auth_impl.generated.resources.auth_password_show
import org.jetbrains.compose.resources.stringResource

/** Calls [onFocusLost] when a field loses focus after having had it (so not on first composition). */
private class FocusLossTracker(private val onFocusLost: () -> Unit) {
    private var hadFocus = false
    fun onChanged(state: FocusState) {
        if (hadFocus && !state.isFocused) onFocusLost()
        hadFocus = state.isFocused
    }
}

/** Email field, marked for password-manager autofill. */
@Composable
internal fun EmailField(
    value: String,
    onValueChange: (String) -> Unit,
    onFocusLost: () -> Unit,
    error: String?,
    enabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val tracker = remember { FocusLossTracker(onFocusLost) }
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(stringResource(Res.string.auth_email_label)) },
        isError = error != null,
        supportingText = error?.let { { Text(it) } },
        singleLine = true,
        enabled = enabled,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next, autoCorrectEnabled = false),
        modifier = modifier
            .fillMaxWidth()
            .semantics { contentType = ContentType.EmailAddress + ContentType.Username }
            .onFocusChanged(tracker::onChanged),
    )
}

/**
 * Password field with a Show/Hide toggle, marked for autofill: [isNewPassword] lets password
 * managers offer to generate and save one. Built on the state-based secure field (no copy, no
 * IME suggestions); the text is owned here and reported through [onValueChange].
 */
@Composable
internal fun PasswordField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    isVisible: Boolean,
    onVisibilityToggle: () -> Unit,
    isNewPassword: Boolean,
    error: String?,
    enabled: Boolean,
    imeAction: ImeAction,
    onImeAction: () -> Unit = {},
    onFocusLost: () -> Unit = {},
    supportingText: String? = null,
    modifier: Modifier = Modifier,
) {
    val tracker = remember { FocusLossTracker(onFocusLost) }
    val textState = rememberTextFieldState(initialText = value)
    val currentOnValueChange by rememberUpdatedState(onValueChange)
    LaunchedEffect(textState) {
        snapshotFlow { textState.text.toString() }.collect { currentOnValueChange(it) }
    }
    OutlinedSecureTextField(
        state = textState,
        label = { Text(label) },
        isError = error != null,
        supportingText = (error ?: supportingText)?.let { { Text(it) } },
        enabled = enabled,
        textObfuscationMode = if (isVisible) TextObfuscationMode.Visible else TextObfuscationMode.RevealLastTyped,
        trailingIcon = {
            TextButton(onClick = onVisibilityToggle, enabled = enabled) {
                Text(stringResource(if (isVisible) Res.string.auth_password_hide else Res.string.auth_password_show))
            }
        },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = imeAction, autoCorrectEnabled = false),
        onKeyboardAction = { onImeAction() },
        modifier = modifier
            .fillMaxWidth()
            .semantics { contentType = if (isNewPassword) ContentType.NewPassword else ContentType.Password }
            .onFocusChanged(tracker::onChanged),
    )
}
