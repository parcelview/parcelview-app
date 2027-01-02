package dev.parcelview.feature.auth.impl.presentation.signin

import androidx.navigation3.runtime.NavKey
import dev.parcelview.core.common.result.Result
import dev.parcelview.feature.auth.impl.domain.error.AuthError
import dev.parcelview.feature.auth.impl.domain.error.EmailError
import dev.parcelview.feature.auth.impl.domain.model.Credential
import dev.parcelview.feature.auth.impl.fake.AuthRepositoryFake
import dev.parcelview.feature.auth.impl.fake.MainDispatcherTest
import dev.parcelview.feature.auth.impl.presentation.signin.SignInViewModel.UiEvent
import dev.parcelview.feature.auth.impl.presentation.signin.SignInViewModel.UiState
import dev.parcelview.feature.auth.navigation.CreateAccount
import dev.parcelview.feature.auth.navigation.SignIn
import dev.parcelview.feature.navigation.testing.NavigatorFake
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

internal class SignInViewModelTest : MainDispatcherTest() {

    private val repository = AuthRepositoryFake()
    private val navigator = NavigatorFake(startDestination = SignIn)
    private val viewModel = SignInViewModel(repository, navigator)
    private val form get() = viewModel.uiState.value as UiState.Form

    private fun fillValid() {
        viewModel.onEvent(UiEvent.EmailChanged("me@example.com"))
        viewModel.onEvent(UiEvent.PasswordChanged("correct horse battery"))
    }

    @Test
    fun submitIsDisabledUntilEmailValidAndPasswordEntered() {
        assertFalse(form.canSubmit)
        viewModel.onEvent(UiEvent.EmailChanged("me@example"))
        viewModel.onEvent(UiEvent.PasswordChanged("x"))
        assertFalse(form.canSubmit)
        viewModel.onEvent(UiEvent.EmailChanged("me@example.com"))
        assertTrue(form.canSubmit)
    }

    @Test
    fun emailErrorAppearsOnlyAfterFocusLoss() {
        viewModel.onEvent(UiEvent.EmailChanged("me@"))
        assertNull(form.emailError)
        viewModel.onEvent(UiEvent.EmailFocusLost)
        assertEquals(EmailError.INVALID, form.emailError)
    }

    @Test
    fun submitSignsInWithPasswordCredential() {
        fillValid()
        viewModel.onEvent(UiEvent.SubmitClicked)
        assertEquals(listOf<Credential>(Credential.Password("me@example.com", "correct horse battery")), repository.signIns)
        assertTrue(form.isSubmitting)
        assertEquals(listOf<NavKey>(SignIn), navigator.backStack)
    }

    @Test
    fun failureShowsErrorAndReenablesForm() {
        repository.result = Result.Failure(AuthError.INVALID_CREDENTIALS)
        fillValid()
        viewModel.onEvent(UiEvent.SubmitClicked)
        assertEquals(AuthError.INVALID_CREDENTIALS, form.error)
        assertFalse(form.isSubmitting)
        assertTrue(form.canSubmit)
    }

    @Test
    fun editingClearsServerError() {
        repository.result = Result.Failure(AuthError.INVALID_CREDENTIALS)
        fillValid()
        viewModel.onEvent(UiEvent.SubmitClicked)
        viewModel.onEvent(UiEvent.PasswordChanged("another password"))
        assertNull(form.error)
    }

    @Test
    fun invalidSubmitRevealsErrorsWithoutCallingServer() {
        viewModel.onEvent(UiEvent.EmailChanged("nope"))
        viewModel.onEvent(UiEvent.SubmitClicked)
        assertEquals(EmailError.INVALID, form.emailError)
        assertTrue(repository.signIns.isEmpty())
    }

    @Test
    fun credentialFromAnotherMethodSignsIn() {
        val credential = Credential.Password("x@example.com", "from an option")
        viewModel.onEvent(UiEvent.CredentialObtained(credential))
        assertEquals(listOf<Credential>(credential), repository.signIns)
    }

    @Test
    fun createAccountNavigates() {
        viewModel.onEvent(UiEvent.CreateAccountClicked)
        assertEquals(listOf(SignIn, CreateAccount), navigator.backStack)
    }
}
