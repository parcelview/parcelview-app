package dev.parcelview.feature.parcels.impl

import androidx.lifecycle.ViewModel
import dev.parcelview.feature.navigation.Navigator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class ParcelDetailViewModel(
    trackingId: String,
    private val navigator: Navigator,
) : ViewModel() {

    sealed interface UiState {
        data class Success(val trackingId: String) : UiState
    }

    sealed interface UiEvent {
        data object BackClicked : UiEvent
    }

    sealed interface UiAction {
        data object NoAction : UiAction
    }

    private val _uiState = MutableStateFlow<UiState>(UiState.Success(trackingId))
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    private val _uiAction = MutableStateFlow<UiAction>(UiAction.NoAction)
    val uiAction: StateFlow<UiAction> = _uiAction.asStateFlow()

    fun onEvent(event: UiEvent) {
        when (event) {
            is UiEvent.BackClicked -> navigator.popBackStack()
        }
    }

    fun onActionConsumed() { _uiAction.value = UiAction.NoAction }
}
