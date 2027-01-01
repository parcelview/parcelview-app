package dev.parcelview.feature.navigation.impl

import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.navigation3.runtime.NavKey
import dev.parcelview.feature.navigation.Navigator

/**
 * Production [Navigator]. The back stack is a Compose [SnapshotStateList], so NavDisplay
 * recomposes when it changes; it is exposed read-only through [backStack].
 */
class NavigatorReal(startDestination: NavKey) : Navigator {

    override val backStack: List<NavKey>
        field: SnapshotStateList<NavKey> = mutableStateListOf(startDestination)

    override fun navigateTo(destination: NavKey) {
        if (backStack.lastOrNull() == destination) return
        backStack.add(destination)
    }

    override fun mainNavigation(destination: NavKey) {
        backStack.clear()
        backStack.add(destination)
    }

    override fun popBackStack(): Boolean {
        if (backStack.size <= 1) return false
        backStack.removeAt(backStack.lastIndex)
        return true
    }
}
