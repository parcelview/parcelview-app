package dev.parcelview.feature.auth.impl.presentation.server

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.parcelview.core.common.result.Result
import dev.parcelview.core.network.server.ServerConfig
import dev.parcelview.core.network.server.ServerConfigRepository
import dev.parcelview.core.network.server.ServerProbe
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * The server picker on the auth screens (only shown while signed out): ParcelView Cloud, or a
 * self-hosted URL that must parse and answer as a ParcelView server before it's selected.
 */
class ServerSelectionViewModel(
    private val serverConfig: ServerConfigRepository,
    private val serverProbe: ServerProbe,
) : ViewModel() {

    sealed interface UiState {
        data class Content(
            val current: ServerConfig,
            val isSheetOpen: Boolean = false,
            /** The sheet's radio choice; not applied until confirmed. */
            val isSelfHostedChosen: Boolean = false,
            val url: String = "",
            /** The entered URL is a valid local-network `http://` address: warn, but allow. */
            val isCleartext: Boolean = false,
            val error: ServerError? = null,
            val isChecking: Boolean = false,
        ) : UiState
    }

    sealed interface UiEvent {
        data object SelectorClicked : UiEvent
        data object SheetDismissed : UiEvent
        data object CloudChosen : UiEvent
        data object SelfHostedChosen : UiEvent
        data class UrlChanged(val url: String) : UiEvent
        data object ConfirmClicked : UiEvent
    }

    sealed interface UiAction {
        data object NoAction : UiAction
    }

    private val _uiState = MutableStateFlow<UiState>(UiState.Content(current = serverConfig.serverConfig.value))
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    private val _uiAction = MutableStateFlow<UiAction>(UiAction.NoAction)
    val uiAction: StateFlow<UiAction> = _uiAction.asStateFlow()

    init {
        viewModelScope.launch {
            serverConfig.serverConfig.collect { server -> updateContent { copy(current = server) } }
        }
    }

    fun onEvent(event: UiEvent) {
        when (event) {
            UiEvent.SelectorClicked -> openSheet()
            UiEvent.SheetDismissed -> updateContent { copy(isSheetOpen = false, isChecking = false) }
            UiEvent.CloudChosen -> updateContent { copy(isSelfHostedChosen = false, error = null) }
            UiEvent.SelfHostedChosen -> updateContent { copy(isSelfHostedChosen = true, error = null) }
            is UiEvent.UrlChanged -> updateContent {
                val parsed = ServerConfig.SelfHosted.parse(event.url)
                copy(url = event.url, error = null, isCleartext = (parsed as? Result.Success)?.data?.isCleartext == true)
            }
            UiEvent.ConfirmClicked -> confirm()
        }
    }

    fun onActionConsumed() { _uiAction.value = UiAction.NoAction }

    private fun openSheet() {
        val current = serverConfig.serverConfig.value
        val selfHosted = current as? ServerConfig.SelfHosted
        updateContent {
            copy(
                isSheetOpen = true,
                isSelfHostedChosen = selfHosted != null,
                url = selfHosted?.baseUrl.orEmpty(),
                isCleartext = selfHosted?.isCleartext == true,
                error = null,
                isChecking = false,
            )
        }
    }

    private fun confirm() {
        val content = content()
        if (content.isChecking) return
        if (!content.isSelfHostedChosen) {
            select(ServerConfig.Cloud)
            return
        }
        val server = when (val parsed = ServerConfig.SelfHosted.parse(content.url)) {
            is Result.Failure -> return updateContent { copy(error = parsed.error.toServerError()) }
            is Result.Success -> parsed.data
        }
        updateContent { copy(isChecking = true, error = null) }
        viewModelScope.launch {
            when (val probe = serverProbe.check(server)) {
                is Result.Success -> if (content().isChecking) select(server)
                is Result.Failure -> updateContent { copy(isChecking = false, error = probe.error.toServerError()) }
            }
        }
    }

    private fun select(server: ServerConfig) {
        serverConfig.select(server)
        updateContent { copy(current = server, isSheetOpen = false, isChecking = false) }
    }

    private fun content() = _uiState.value as UiState.Content

    private fun updateContent(change: UiState.Content.() -> UiState.Content) {
        _uiState.update { (it as UiState.Content).change() }
    }
}
