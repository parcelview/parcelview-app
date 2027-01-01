package dev.parcelview.feature.auth.impl.presentation.createaccount

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.parcelview.core.common.result.onFailure
import dev.parcelview.feature.auth.impl.domain.error.AuthError
import dev.parcelview.feature.auth.impl.domain.error.EmailError
import dev.parcelview.feature.auth.impl.domain.error.PasswordError
import dev.parcelview.feature.auth.impl.domain.repository.AuthRepository
import dev.parcelview.feature.auth.impl.domain.validation.CredentialsValidator
import dev.parcelview.feature.navigation.Navigator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Creates an account with email and password, then signs in. Like sign-in, success doesn't
 * navigate: the session change swaps the root screen.
 */
class CreateAccountViewModel(
    private val authRepository: AuthRepository,
    private val navigator: Navigator,
) : ViewModel() {

    sealed interface UiState {
        data class Form(
            val email: String = "",
            val password: String = "",
            val confirmPassword: String = "",
            val isPasswordVisible: Boolean = false,
            /** Each field's error is shown once it has lost focus or a submit was attempted. */
            val emailError: EmailError? = null,
            val passwordError: PasswordError? = null,
            val passwordsMismatch: Boolean = false,
            val canSubmit: Boolean = false,
            val isSubmitting: Boolean = false,
            val error: AuthError? = null,
        ) : UiState
    }

    sealed interface UiEvent {
        data class EmailChanged(val email: String) : UiEvent
        data object EmailFocusLost : UiEvent
        data class PasswordChanged(val password: String) : UiEvent
        data object PasswordFocusLost : UiEvent
        data class ConfirmPasswordChanged(val password: String) : UiEvent
        data object ConfirmPasswordFocusLost : UiEvent
        data object PasswordVisibilityToggled : UiEvent
        data object SubmitClicked : UiEvent

        /** "Already have an account? Sign in", including after EMAIL_ALREADY_REGISTERED. */
        data object SignInClicked : UiEvent
    }

    sealed interface UiAction {
        data object NoAction : UiAction
    }

    private enum class Field { EMAIL, PASSWORD, CONFIRM }

    private val touched = mutableSetOf<Field>()

    private val _uiState = MutableStateFlow<UiState>(UiState.Form())
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    private val _uiAction = MutableStateFlow<UiAction>(UiAction.NoAction)
    val uiAction: StateFlow<UiAction> = _uiAction.asStateFlow()

    fun onEvent(event: UiEvent) {
        when (event) {
            is UiEvent.EmailChanged -> updateForm { copy(email = event.email, error = null) }
            UiEvent.EmailFocusLost -> touch(Field.EMAIL)
            is UiEvent.PasswordChanged -> updateForm { copy(password = event.password, error = null) }
            UiEvent.PasswordFocusLost -> touch(Field.PASSWORD)
            is UiEvent.ConfirmPasswordChanged -> updateForm { copy(confirmPassword = event.password, error = null) }
            UiEvent.ConfirmPasswordFocusLost -> touch(Field.CONFIRM)
            UiEvent.PasswordVisibilityToggled -> updateForm { copy(isPasswordVisible = !isPasswordVisible) }
            UiEvent.SubmitClicked -> submit()
            UiEvent.SignInClicked -> navigator.popBackStack()
        }
    }

    fun onActionConsumed() { _uiAction.value = UiAction.NoAction }

    private fun touch(field: Field) {
        touched += field
        updateForm { this }
    }

    private fun submit() {
        touched += Field.entries
        val form = updateForm { this }
        if (!form.canSubmit) return
        updateForm { copy(isSubmitting = true, error = null) }
        viewModelScope.launch {
            authRepository.createAccount(form.email, form.password)
                .onFailure { error -> updateForm { copy(isSubmitting = false, error = error) } }
        }
    }

    /** Applies [change], then recomputes validation and canSubmit. */
    private fun updateForm(change: UiState.Form.() -> UiState.Form): UiState.Form {
        _uiState.update { state ->
            val changed = (state as UiState.Form).change()
            val emailError = CredentialsValidator.validateEmail(changed.email)
            val passwordError = CredentialsValidator.validatePassword(changed.password)
            val mismatch = changed.confirmPassword != changed.password
            changed.copy(
                emailError = emailError.takeIf { Field.EMAIL in touched },
                passwordError = passwordError.takeIf { Field.PASSWORD in touched },
                passwordsMismatch = mismatch && Field.CONFIRM in touched,
                canSubmit = emailError == null && passwordError == null && !mismatch && !changed.isSubmitting,
            )
        }
        return _uiState.value as UiState.Form
    }
}
