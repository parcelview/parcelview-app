package dev.parcelview.feature.scanner.wiring

import dev.parcelview.feature.scanner.impl.ScannerViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val scannerModule = module {
    viewModelOf(::ScannerViewModel)
}
