package dev.parcelview.feature.settings.wiring

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import dev.parcelview.feature.settings.Settings
import dev.parcelview.feature.settings.impl.SettingsScreen

/** Registers the settings feature's screens for its NavKeys. */
fun EntryProviderScope<NavKey>.settingsEntries() {
    entry<Settings> { SettingsScreen() }
}
