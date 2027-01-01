package dev.parcelview.feature.parcels.impl

import androidx.lifecycle.ViewModel
import dev.parcelview.feature.navigation.Navigator
import dev.parcelview.feature.parcels.ParcelDetail
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class ParcelsViewModel(private val navigator: Navigator) : ViewModel() {

    sealed interface UiState {
        data object Loading : UiState
        data class Success(val parcels: List<String>) : UiState
        data class Error(val message: String) : UiState
    }

    sealed interface UiEvent {
        data class ParcelClicked(val trackingId: String) : UiEvent
        data object RefreshRequested : UiEvent
    }

    sealed interface UiAction {
        data object NoAction : UiAction
    }

    private val _uiState = MutableStateFlow<UiState>(UiState.Loading)
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    private val _uiAction = MutableStateFlow<UiAction>(UiAction.NoAction)
    val uiAction: StateFlow<UiAction> = _uiAction.asStateFlow()

    fun onEvent(event: UiEvent) {
        when (event) {
            is UiEvent.ParcelClicked -> navigator.navigateTo(ParcelDetail(event.trackingId))
            is UiEvent.RefreshRequested -> { /* TODO: load parcels */ }
        }
    }

    fun onActionConsumed() { _uiAction.value = UiAction.NoAction }
}
