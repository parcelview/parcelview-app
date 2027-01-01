package dev.parcelview.feature.navigation.testing

import androidx.navigation3.runtime.NavKey
import dev.parcelview.feature.navigation.Navigator

/**
 * Test [Navigator] with the same rules as NavigatorReal, on a plain list.
 * Assert on [backStack] after exercising the code under test.
 */
class NavigatorFake(startDestination: NavKey) : Navigator {

    override val backStack: List<NavKey>
        field = mutableListOf(startDestination)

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
