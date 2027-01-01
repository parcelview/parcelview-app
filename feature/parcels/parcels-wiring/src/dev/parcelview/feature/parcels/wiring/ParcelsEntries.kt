package dev.parcelview.feature.parcels.wiring

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import dev.parcelview.feature.parcels.ParcelDetail
import dev.parcelview.feature.parcels.ParcelsList
import dev.parcelview.feature.parcels.impl.ParcelDetailScreen
import dev.parcelview.feature.parcels.impl.ParcelsListScreen

/** Registers the parcels feature's screens for its NavKeys. */
fun EntryProviderScope<NavKey>.parcelsEntries(
    onNavigate: (NavKey) -> Unit,
    onBack: () -> Unit,
) {
    entry<ParcelsList> {
        ParcelsListScreen(onParcelClick = { trackingId -> onNavigate(ParcelDetail(trackingId)) })
    }
    entry<ParcelDetail> { key ->
        ParcelDetailScreen(trackingId = key.trackingId, onBack = onBack)
    }
}
