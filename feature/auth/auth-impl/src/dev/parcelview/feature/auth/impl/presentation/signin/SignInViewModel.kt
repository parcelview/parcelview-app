package dev.parcelview.feature.auth.impl.presentation.signin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.parcelview.core.common.result.onFailure
import dev.parcelview.feature.auth.impl.domain.error.AuthError
import dev.parcelview.feature.auth.impl.domain.error.EmailError
import dev.parcelview.feature.auth.impl.domain.model.Credential
import dev.parcelview.feature.auth.impl.domain.repository.AuthRepository
import dev.parcelview.feature.auth.impl.domain.validation.CredentialsValidator
import dev.parcelview.feature.auth.navigation.CreateAccount
import dev.parcelview.feature.navigation.Navigator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Sign-in with email and password, or any registered `SignInOption`. A successful sign-in doesn't
 * navigate: the session becomes SignedIn and the app shell swaps the root screen.
 */
class SignInViewModel(
    private val authRepository: AuthRepository,
    private val navigator: Navigator,
) : ViewModel() {

    sealed interface UiState {
        data class Form(
            val email: String = "",
            val password: String = "",
            val isPasswordVisible: Boolean = false,
            /** Shown once the email field has lost focus or a submit was attempted. */
            val emailError: EmailError? = null,
            val canSubmit: Boolean = false,
            val isSubmitting: Boolean = false,
            val error: AuthError? = null,
        ) : UiState
    }

    sealed interface UiEvent {
        data class EmailChanged(val email: String) : UiEvent
        data object EmailFocusLost : UiEvent
        data class PasswordChanged(val password: String) : UiEvent
        data object PasswordVisibilityToggled : UiEvent
        data object SubmitClicked : UiEvent
        data class CredentialObtained(val credential: Credential) : UiEvent
        data object CreateAccountClicked : UiEvent
    }

    sealed interface UiAction {
        data object NoAction : UiAction
    }

    private var emailTouched = false

    private val _uiState = MutableStateFlow<UiState>(UiState.Form())
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    private val _uiAction = MutableStateFlow<UiAction>(UiAction.NoAction)
    val uiAction: StateFlow<UiAction> = _uiAction.asStateFlow()

    fun onEvent(event: UiEvent) {
        when (event) {
            is UiEvent.EmailChanged -> updateForm { copy(email = event.email, error = null) }
            UiEvent.EmailFocusLost -> {
                emailTouched = true
                updateForm { this }
            }
            is UiEvent.PasswordChanged -> updateForm { copy(password = event.password, error = null) }
            UiEvent.PasswordVisibilityToggled -> updateForm { copy(isPasswordVisible = !isPasswordVisible) }
            UiEvent.SubmitClicked -> submitPassword()
            is UiEvent.CredentialObtained -> signIn(event.credential)
            UiEvent.CreateAccountClicked -> navigator.navigateTo(CreateAccount)
        }
    }

    fun onActionConsumed() { _uiAction.value = UiAction.NoAction }

    private fun submitPassword() {
        emailTouched = true
        val form = updateForm { this }
        if (form.canSubmit) signIn(Credential.Password(form.email, form.password))
    }

    private fun signIn(credential: Credential) {
        if (form().isSubmitting) return
        updateForm { copy(isSubmitting = true, error = null) }
        viewModelScope.launch {
            authRepository.signIn(credential)
                .onFailure { error -> updateForm { copy(isSubmitting = false, error = error) } }
        }
    }

    private fun form() = _uiState.value as UiState.Form

    /** Applies [change], then recomputes the derived fields (validation, canSubmit). */
    private fun updateForm(change: UiState.Form.() -> UiState.Form): UiState.Form {
        _uiState.update { state ->
            val changed = (state as UiState.Form).change()
            val emailError = CredentialsValidator.validateEmail(changed.email)
            changed.copy(
                emailError = emailError.takeIf { emailTouched },
                canSubmit = emailError == null &&
                    changed.password.isNotEmpty() &&
                    changed.password.length <= CredentialsValidator.PASSWORD_MAX_LENGTH &&
                    !changed.isSubmitting,
            )
        }
        return form()
    }
}
