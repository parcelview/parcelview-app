package dev.parcelview.feature.navigation

import androidx.navigation3.runtime.NavKey

/**
 * App-wide navigation. Features inject it (usually into a ViewModel) and navigate by NavKey;
 * they never touch the back stack directly. All calls must happen on the main thread.
 *
 * The back stack is never empty: it starts with the app's start destination, [popBackStack]
 * never removes the root, and [mainNavigation] always leaves exactly one key.
 */
interface Navigator {

    /** Current back stack, root first. Read-only; it changes only through this interface. */
    val backStack: List<NavKey>

    /** Pushes [destination]. Ignored if [destination] is already on top (e.g. a double tap). */
    fun navigateTo(destination: NavKey)

    /** Clears the back stack and makes [destination] its only (root) entry. */
    fun mainNavigation(destination: NavKey)

    /** Pops the top entry. Returns false and does nothing when only the root is left. */
    fun popBackStack(): Boolean
}
