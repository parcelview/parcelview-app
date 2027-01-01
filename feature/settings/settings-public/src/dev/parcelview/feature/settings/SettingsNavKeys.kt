package dev.parcelview.feature.settings

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** Every NavKey of the settings feature. */
sealed interface SettingsNavKey : NavKey {
    companion object {
        /** Feature name used to register this feature's navigation entries (`navigationEntries`). */
        const val FEATURE_NAME = "settings"
    }
}

@Serializable data object Settings : SettingsNavKey
