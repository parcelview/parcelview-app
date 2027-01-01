package dev.parcelview.feature.scanner

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** Every NavKey of the scanner feature. */
sealed interface ScannerNavKey : NavKey {
    companion object {
        /** Feature name used to register this feature's navigation entries (`navigationEntries`). */
        const val FEATURE_NAME = "scanner"
    }
}

@Serializable data object Scanner : ScannerNavKey
