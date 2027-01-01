package dev.parcelview.feature.auth.impl.presentation.createaccount

import androidx.navigation3.runtime.NavKey
import dev.parcelview.core.common.result.Result
import dev.parcelview.feature.auth.impl.domain.error.AuthError
import dev.parcelview.feature.auth.impl.domain.error.PasswordError
import dev.parcelview.feature.auth.impl.fake.AuthRepositoryFake
import dev.parcelview.feature.auth.impl.fake.MainDispatcherTest
import dev.parcelview.feature.auth.impl.presentation.createaccount.CreateAccountViewModel.UiEvent
import dev.parcelview.feature.auth.impl.presentation.createaccount.CreateAccountViewModel.UiState
import dev.parcelview.feature.auth.navigation.CreateAccount
import dev.parcelview.feature.auth.navigation.SignIn
import dev.parcelview.feature.navigation.testing.NavigatorFake
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

internal class CreateAccountViewModelTest : MainDispatcherTest() {

    private val repository = AuthRepositoryFake()
    private val navigator = NavigatorFake(startDestination = SignIn).apply { navigateTo(CreateAccount) }
    private val viewModel = CreateAccountViewModel(repository, navigator)
    private val form get() = viewModel.uiState.value as UiState.Form

    private fun fill(password: String = "correct horse battery", confirm: String = password) {
        viewModel.onEvent(UiEvent.EmailChanged("me@example.com"))
        viewModel.onEvent(UiEvent.PasswordChanged(password))
        viewModel.onEvent(UiEvent.ConfirmPasswordChanged(confirm))
    }

    @Test
    fun validFormCreatesAccount() {
        fill()
        assertTrue(form.canSubmit)
        viewModel.onEvent(UiEvent.SubmitClicked)
        assertEquals(listOf("me@example.com" to "correct horse battery"), repository.createdAccounts)
    }

    @Test
    fun shortPasswordBlocksSubmitAndShowsErrorAfterFocusLoss() {
        fill(password = "short")
        assertFalse(form.canSubmit)
        assertNull(form.passwordError)
        viewModel.onEvent(UiEvent.PasswordFocusLost)
        assertEquals(PasswordError.TOO_SHORT, form.passwordError)
    }

    @Test
    fun mismatchBlocksSubmitAndShowsAfterFocusLoss() {
        fill(confirm = "correct horse batterx")
        assertFalse(form.canSubmit)
        assertFalse(form.passwordsMismatch)
        viewModel.onEvent(UiEvent.ConfirmPasswordFocusLost)
        assertTrue(form.passwordsMismatch)
    }

    @Test
    fun submitRevealsAllErrors() {
        viewModel.onEvent(UiEvent.PasswordChanged("short"))
        viewModel.onEvent(UiEvent.SubmitClicked)
        assertEquals(PasswordError.TOO_SHORT, form.passwordError)
        assertTrue(form.emailError != null)
        assertTrue(repository.createdAccounts.isEmpty())
    }

    @Test
    fun takenEmailShowsErrorAndSignInGoesBack() {
        repository.result = Result.Failure(AuthError.EMAIL_ALREADY_REGISTERED)
        fill()
        viewModel.onEvent(UiEvent.SubmitClicked)
        assertEquals(AuthError.EMAIL_ALREADY_REGISTERED, form.error)
        viewModel.onEvent(UiEvent.SignInClicked)
        assertEquals(listOf<NavKey>(SignIn), navigator.backStack)
    }
}
