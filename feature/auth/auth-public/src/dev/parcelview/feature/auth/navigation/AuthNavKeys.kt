package dev.parcelview.feature.auth.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** Every NavKey of the auth feature. The app shows these as the root while signed out. */
sealed interface AuthNavKey : NavKey {
    companion object {
        /** Feature name used to register this feature's navigation entries (`navigationEntries`). */
        const val FEATURE_NAME = "auth"
    }
}

@Serializable data object SignIn : AuthNavKey
@Serializable data object CreateAccount : AuthNavKey
