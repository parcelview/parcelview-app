package dev.parcelview.feature.parcels.wiring

import dev.parcelview.feature.navigation.navigationEntries
import dev.parcelview.feature.parcels.ParcelDetail
import dev.parcelview.feature.parcels.ParcelsList
import dev.parcelview.feature.parcels.ParcelsNavKey
import dev.parcelview.feature.parcels.impl.ParcelDetailScreen
import dev.parcelview.feature.parcels.impl.ParcelDetailViewModel
import dev.parcelview.feature.parcels.impl.ParcelsListScreen
import dev.parcelview.feature.parcels.impl.ParcelsViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val parcelsModule = module {
    viewModelOf(::ParcelsViewModel)
    viewModelOf(::ParcelDetailViewModel)

    navigationEntries(ParcelsNavKey.FEATURE_NAME) {
        entry<ParcelsList> { ParcelsListScreen() }
        entry<ParcelDetail> { key -> ParcelDetailScreen(trackingId = key.trackingId) }
    }
}
