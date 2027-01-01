package dev.parcelview.feature.auth.impl.presentation.signin

import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.input.ImeAction
import auth_impl.generated.resources.Res
import auth_impl.generated.resources.auth_create_account_link
import auth_impl.generated.resources.auth_no_account
import auth_impl.generated.resources.auth_password_label
import auth_impl.generated.resources.auth_sign_in_button
import auth_impl.generated.resources.auth_sign_in_title
import dev.parcelview.feature.auth.impl.presentation.components.AuthFormLayout
import dev.parcelview.feature.auth.impl.presentation.components.EmailField
import dev.parcelview.feature.auth.impl.presentation.components.FormError
import dev.parcelview.feature.auth.impl.presentation.components.PasswordField
import dev.parcelview.feature.auth.impl.presentation.components.SubmitButton
import dev.parcelview.feature.auth.impl.presentation.option.SignInOption
import dev.parcelview.feature.auth.impl.presentation.server.ServerSelector
import dev.parcelview.feature.auth.impl.presentation.signin.SignInViewModel.UiEvent
import dev.parcelview.feature.auth.impl.presentation.signin.SignInViewModel.UiState
import dev.parcelview.feature.auth.impl.presentation.text.message
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.getKoin
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun SignInScreen(viewModel: SignInViewModel = koinViewModel()) {
    val state by viewModel.uiState.collectAsState()
    val koin = getKoin()
    val options = remember { koin.getAll<SignInOption>() }

    when (val s = state) {
        is UiState.Form -> AuthFormLayout(title = stringResource(Res.string.auth_sign_in_title)) {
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
                isNewPassword = false,
                error = null,
                enabled = !s.isSubmitting,
                imeAction = ImeAction.Done,
                onImeAction = { viewModel.onEvent(UiEvent.SubmitClicked) },
            )
            s.error?.let { FormError(it.message()) }
            SubmitButton(
                text = stringResource(Res.string.auth_sign_in_button),
                enabled = s.canSubmit,
                isLoading = s.isSubmitting,
                onClick = { viewModel.onEvent(UiEvent.SubmitClicked) },
            )
            options.forEach { option ->
                option.Content(enabled = !s.isSubmitting) { credential -> viewModel.onEvent(UiEvent.CredentialObtained(credential)) }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(Res.string.auth_no_account), style = MaterialTheme.typography.bodyMedium)
                TextButton(onClick = { viewModel.onEvent(UiEvent.CreateAccountClicked) }, enabled = !s.isSubmitting) {
                    Text(stringResource(Res.string.auth_create_account_link))
                }
            }
        }
    }
}
