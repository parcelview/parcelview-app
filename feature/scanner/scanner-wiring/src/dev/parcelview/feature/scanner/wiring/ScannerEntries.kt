package dev.parcelview.feature.scanner.wiring

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import dev.parcelview.feature.scanner.Scanner
import dev.parcelview.feature.scanner.impl.ScannerScreen

/** Registers the scanner feature's screens for its NavKeys. */
fun EntryProviderScope<NavKey>.scannerEntries() {
    entry<Scanner> { ScannerScreen() }
}
