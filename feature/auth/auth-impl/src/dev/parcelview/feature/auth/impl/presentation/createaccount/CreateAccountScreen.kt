package dev.parcelview.feature.auth.impl.presentation.createaccount

import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.input.ImeAction
import auth_impl.generated.resources.Res
import auth_impl.generated.resources.auth_confirm_password_label
import auth_impl.generated.resources.auth_create_account_button
import auth_impl.generated.resources.auth_create_account_title
import auth_impl.generated.resources.auth_error_passwords_mismatch
import auth_impl.generated.resources.auth_have_account
import auth_impl.generated.resources.auth_password_hint
import auth_impl.generated.resources.auth_password_label
import auth_impl.generated.resources.auth_sign_in_link
import dev.parcelview.feature.auth.impl.domain.error.AuthError
import dev.parcelview.feature.auth.impl.domain.validation.CredentialsValidator
import dev.parcelview.feature.auth.impl.presentation.components.AuthFormLayout
import dev.parcelview.feature.auth.impl.presentation.components.EmailField
import dev.parcelview.feature.auth.impl.presentation.components.FormError
import dev.parcelview.feature.auth.impl.presentation.components.PasswordField
import dev.parcelview.feature.auth.impl.presentation.components.SubmitButton
import dev.parcelview.feature.auth.impl.presentation.createaccount.CreateAccountViewModel.UiEvent
import dev.parcelview.feature.auth.impl.presentation.createaccount.CreateAccountViewModel.UiState
import dev.parcelview.feature.auth.impl.presentation.server.ServerSelector
import dev.parcelview.feature.auth.impl.presentation.text.message
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun CreateAccountScreen(viewModel: CreateAccountViewModel = koinViewModel()) {
    val state by viewModel.uiState.collectAsState()

    when (val s = state) {
        is UiState.Form -> AuthFormLayout(title = stringResource(Res.string.auth_create_account_title)) {
            ServerSelector(enabled = !s.isSubmitting)
            EmailField(
                value = s.email,
                onValueChange = { viewModel.onEvent(UiEvent.EmailChanged(it)) },
                onFocusLost = { viewModel.onEvent(UiEvent.EmailFocusLost) },
                error = s.emailError?.message(),
                enabled = !s.isSubmitting,
            )
            PasswordField(
                value = s.password,
                onValueChange = { viewModel.onEvent(UiEvent.PasswordChanged(it)) },
                label = stringResource(Res.string.auth_password_label),
                isVisible = s.isPasswordVisible,
                onVisibilityToggle = { viewModel.onEvent(UiEvent.PasswordVisibilityToggled) },
                isNewPassword = true,
                error = s.passwordError?.message(),
                supportingText = stringResource(Res.string.auth_password_hint, CredentialsValidator.PASSWORD_MIN_LENGTH),
                enabled = !s.isSubmitting,
                imeAction = ImeAction.Next,
                onFocusLost = { viewModel.onEvent(UiEvent.PasswordFocusLost) },
            )
            PasswordField(
                value = s.confirmPassword,
                onValueChange = { viewModel.onEvent(UiEvent.ConfirmPasswordChanged(it)) },
                label = stringResource(Res.string.auth_confirm_password_label),
                isVisible = s.isPasswordVisible,
                onVisibilityToggle = { viewModel.onEvent(UiEvent.PasswordVisibilityToggled) },
                isNewPassword = true,
                error = if (s.passwordsMismatch) stringResource(Res.string.auth_error_passwords_mismatch) else null,
                enabled = !s.isSubmitting,
                imeAction = ImeAction.Done,
                onImeAction = { viewModel.onEvent(UiEvent.SubmitClicked) },
                onFocusLost = { viewModel.onEvent(UiEvent.ConfirmPasswordFocusLost) },
            )
            s.error?.let { error ->
                FormError(error.message())
                if (error == AuthError.EMAIL_ALREADY_REGISTERED) {
                    TextButton(onClick = { viewModel.onEvent(UiEvent.SignInClicked) }) {
                        Text(stringResource(Res.string.auth_sign_in_link))
                    }
                }
            }
            SubmitButton(
                text = stringResource(Res.string.auth_create_account_button),
                enabled = s.canSubmit,
                isLoading = s.isSubmitting,
                onClick = { viewModel.onEvent(UiEvent.SubmitClicked) },
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(Res.string.auth_have_account), style = MaterialTheme.typography.bodyMedium)
                TextButton(onClick = { viewModel.onEvent(UiEvent.SignInClicked) }, enabled = !s.isSubmitting) {
                    Text(stringResource(Res.string.auth_sign_in_link))
                }
            }
        }
    }
}
