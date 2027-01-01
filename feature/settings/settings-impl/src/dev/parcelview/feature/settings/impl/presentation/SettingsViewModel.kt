package dev.parcelview.feature.settings.impl.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.parcelview.core.common.result.Result
import dev.parcelview.core.network.server.ServerConfigRepository
import dev.parcelview.feature.auth.account.AccountRepository
import dev.parcelview.feature.auth.session.SessionRepository
import dev.parcelview.feature.auth.session.SessionState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Account settings. Signing out or deleting the account ends the session; the app shell then
 * returns to sign-in on its own, so nothing here navigates.
 */
class SettingsViewModel(
    private val sessionRepository: SessionRepository,
    private val accountRepository: AccountRepository,
    serverConfig: ServerConfigRepository,
) : ViewModel() {

    sealed interface UiState {
        data class Content(
            val email: String? = null,
            /** Read-only here: the server can only be changed while signed out. */
            val serverName: String = "",
            val isDeleteDialogOpen: Boolean = false,
            val isDeleting: Boolean = false,
            val deleteFailed: Boolean = false,
        ) : UiState
    }

    sealed interface UiEvent {
        data object SignOutClicked : UiEvent
        data object DeleteAccountClicked : UiEvent
        data object DeleteConfirmed : UiEvent
        data object DeleteDismissed : UiEvent
    }

    sealed interface UiAction {
        data object NoAction : UiAction
    }

    private val _uiState = MutableStateFlow<UiState>(UiState.Content())
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    private val _uiAction = MutableStateFlow<UiAction>(UiAction.NoAction)
    val uiAction: StateFlow<UiAction> = _uiAction.asStateFlow()

    init {
        viewModelScope.launch {
            combine(sessionRepository.session, serverConfig.serverConfig) { session, server ->
                (session as? SessionState.SignedIn)?.user?.email to server.displayName
            }.collect { (email, serverName) -> updateContent { copy(email = email, serverName = serverName) } }
        }
    }

    fun onEvent(event: UiEvent) {
        when (event) {
            UiEvent.SignOutClicked -> viewModelScope.launch { sessionRepository.signOut() }
            UiEvent.DeleteAccountClicked -> updateContent { copy(isDeleteDialogOpen = true, deleteFailed = false) }
            UiEvent.DeleteDismissed -> updateContent { if (isDeleting) this else copy(isDeleteDialogOpen = false) }
            UiEvent.DeleteConfirmed -> deleteAccount()
        }
    }

    fun onActionConsumed() { _uiAction.value = UiAction.NoAction }

    private fun deleteAccount() {
        if (content().isDeleting) return
        updateContent { copy(isDeleting = true, deleteFailed = false) }
        viewModelScope.launch {
            when (accountRepository.deleteAccount()) {
                is Result.Success -> updateContent { copy(isDeleting = false, isDeleteDialogOpen = false) }
                is Result.Failure -> updateContent { copy(isDeleting = false, deleteFailed = true) }
            }
        }
    }

    private fun content() = _uiState.value as UiState.Content

    private fun updateContent(change: UiState.Content.() -> UiState.Content) {
        _uiState.update { (it as UiState.Content).change() }
    }
}
