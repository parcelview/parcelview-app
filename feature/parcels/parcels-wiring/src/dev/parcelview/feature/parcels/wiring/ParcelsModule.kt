package dev.parcelview.feature.parcels.wiring

import dev.parcelview.feature.parcels.impl.ParcelsViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val parcelsModule = module {
    viewModelOf(::ParcelsViewModel)
}
