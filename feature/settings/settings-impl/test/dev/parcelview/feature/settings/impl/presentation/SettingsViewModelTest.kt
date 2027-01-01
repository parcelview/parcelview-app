package dev.parcelview.feature.settings.impl.presentation

import dev.parcelview.core.common.error.DataError
import dev.parcelview.core.common.result.Result
import dev.parcelview.core.testing.network.ServerConfigRepositoryFake
import dev.parcelview.feature.auth.session.SessionState
import dev.parcelview.feature.auth.session.User
import dev.parcelview.feature.auth.testing.AccountRepositoryFake
import dev.parcelview.feature.auth.testing.SessionRepositoryFake
import dev.parcelview.feature.settings.impl.presentation.SettingsViewModel.UiEvent
import dev.parcelview.feature.settings.impl.presentation.SettingsViewModel.UiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SettingsViewModelTest {

    init {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun resetMain() = Dispatchers.resetMain()

    private val session = SessionRepositoryFake(SessionState.SignedIn(User("u1", "me@example.com")))
    private val account = AccountRepositoryFake(session = session)
    private val viewModel = SettingsViewModel(session, account, ServerConfigRepositoryFake())
    private val content get() = viewModel.uiState.value as UiState.Content

    @Test
    fun showsUserAndServer() {
        assertEquals("me@example.com", content.email)
        assertEquals("parcelview.dev", content.serverName)
    }

    @Test
    fun signOutEndsSession() {
        viewModel.onEvent(UiEvent.SignOutClicked)
        assertEquals(1, session.signOutCalls)
        assertEquals(SessionState.SignedOut, session.session.value)
    }

    @Test
    fun deleteNeedsConfirmation() {
        viewModel.onEvent(UiEvent.DeleteAccountClicked)
        assertTrue(content.isDeleteDialogOpen)
        assertEquals(0, account.deleteCalls)
        viewModel.onEvent(UiEvent.DeleteDismissed)
        assertFalse(content.isDeleteDialogOpen)
        assertEquals(0, account.deleteCalls)
    }

    @Test
    fun confirmedDeleteEndsSession() {
        viewModel.onEvent(UiEvent.DeleteAccountClicked)
        viewModel.onEvent(UiEvent.DeleteConfirmed)
        assertEquals(1, account.deleteCalls)
        assertEquals(SessionState.SignedOut, session.session.value)
        assertFalse(content.isDeleteDialogOpen)
    }

    @Test
    fun failedDeleteKeepsDialogWithError() {
        account.deleteResult = Result.Failure(DataError.Network.Unreachable)
        viewModel.onEvent(UiEvent.DeleteAccountClicked)
        viewModel.onEvent(UiEvent.DeleteConfirmed)
        assertTrue(content.isDeleteDialogOpen)
        assertTrue(content.deleteFailed)
        assertFalse(content.isDeleting)
    }
}
