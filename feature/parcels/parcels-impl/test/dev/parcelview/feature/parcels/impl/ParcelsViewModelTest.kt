package dev.parcelview.feature.parcels.impl

import androidx.navigation3.runtime.NavKey
import dev.parcelview.feature.navigation.testing.NavigatorFake
import dev.parcelview.feature.parcels.ParcelDetail
import dev.parcelview.feature.parcels.ParcelsList
import kotlin.test.Test
import kotlin.test.assertEquals

class ParcelsViewModelTest {

    @Test
    fun parcelClickedNavigatesToDetail() {
        val navigator = NavigatorFake(startDestination = ParcelsList)
        val viewModel = ParcelsViewModel(navigator)

        viewModel.onEvent(ParcelsViewModel.UiEvent.ParcelClicked("TRK-1"))

        assertEquals(listOf<NavKey>(ParcelsList, ParcelDetail("TRK-1")), navigator.backStack)
    }
}
