package dev.parcelview.feature.parcels.impl

import androidx.navigation3.runtime.NavKey
import dev.parcelview.feature.navigation.testing.NavigatorFake
import dev.parcelview.feature.parcels.ParcelDetail
import dev.parcelview.feature.parcels.ParcelsList
import kotlin.test.Test
import kotlin.test.assertEquals

class ParcelDetailViewModelTest {

    @Test
    fun startsWithTrackingId() {
        val viewModel = ParcelDetailViewModel("TRK-1", NavigatorFake(ParcelsList))

        assertEquals(ParcelDetailViewModel.UiState.Success("TRK-1"), viewModel.uiState.value)
    }

    @Test
    fun backClickedPopsBackStack() {
        val navigator = NavigatorFake(startDestination = ParcelsList)
        navigator.navigateTo(ParcelDetail("TRK-1"))
        val viewModel = ParcelDetailViewModel("TRK-1", navigator)

        viewModel.onEvent(ParcelDetailViewModel.UiEvent.BackClicked)

        assertEquals(listOf<NavKey>(ParcelsList), navigator.backStack)
    }
}
