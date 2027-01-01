package dev.parcelview.feature.settings.wiring

import dev.parcelview.feature.navigation.navigationEntries
import dev.parcelview.feature.settings.Settings
import dev.parcelview.feature.settings.SettingsNavKey
import dev.parcelview.feature.settings.impl.SettingsScreen
import dev.parcelview.feature.settings.impl.SettingsViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val settingsModule = module {
    viewModelOf(::SettingsViewModel)

    navigationEntries(SettingsNavKey.FEATURE_NAME) {
        entry<Settings> { SettingsScreen() }
    }
}
