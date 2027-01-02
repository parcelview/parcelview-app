package dev.parcelview.app.navigation

import androidx.navigation3.runtime.NavKey
import dev.parcelview.feature.auth.navigation.AuthNavKey
import dev.parcelview.feature.auth.navigation.SignIn
import dev.parcelview.feature.auth.session.SessionState
import dev.parcelview.feature.parcels.ParcelsList

/** Where a signed-in user lands. TEMPORARY: becomes the home screen once it exists. */
internal val SignedInRoot: NavKey = ParcelsList

/**
 * The root the back stack must be reset to for [session], or `null` if [currentRoot] already
 * fits. Signed out means an auth screen; signed in means anything but one. While restoring,
 * nothing is shown, so nothing changes.
 *
 * This is how sign-in, sign-out and an expired session navigate: no ViewModel does it.
 */
internal fun requiredRoot(session: SessionState, currentRoot: NavKey): NavKey? = when (session) {
    SessionState.Restoring -> null
    SessionState.SignedOut -> if (currentRoot is AuthNavKey) null else SignIn
    is SessionState.SignedIn -> if (currentRoot is AuthNavKey) SignedInRoot else null
}
