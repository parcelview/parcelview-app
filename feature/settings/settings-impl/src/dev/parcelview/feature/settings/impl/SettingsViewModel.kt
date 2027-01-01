package dev.parcelview.feature.settings.impl

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SettingsViewModel : ViewModel() {

    sealed interface UiState {
        data object Idle : UiState
    }

    sealed interface UiEvent

    sealed interface UiAction {
        data object NoAction : UiAction
    }

    private val _uiState = MutableStateFlow<UiState>(UiState.Idle)
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()
}
