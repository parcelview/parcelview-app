package dev.parcelview.feature.scanner.wiring

import dev.parcelview.feature.navigation.navigationEntries
import dev.parcelview.feature.scanner.Scanner
import dev.parcelview.feature.scanner.ScannerNavKey
import dev.parcelview.feature.scanner.impl.ScannerScreen
import dev.parcelview.feature.scanner.impl.ScannerViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val scannerModule = module {
    viewModelOf(::ScannerViewModel)

    navigationEntries(ScannerNavKey.FEATURE_NAME) {
        entry<Scanner> { ScannerScreen() }
    }
}
