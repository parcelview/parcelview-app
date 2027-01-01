package dev.parcelview.feature.navigation.impl

import androidx.navigation3.runtime.NavKey
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private data object Root : NavKey
private data object Other : NavKey
private data class Detail(val id: String) : NavKey

/**
 * Backstacks are compared via toList(): on Kotlin/Native and Wasm, a plain List isn't equal to a
 * SnapshotStateList with the same contents (JVM list equality is structural across types).
 */
class NavigatorRealTest {

    @Test
    fun startsWithStartDestination() {
        assertEquals(listOf<NavKey>(Root), NavigatorReal(Root).backStack.toList())
    }

    @Test
    fun navigateToPushesDestination() {
        val navigator = NavigatorReal(Root)
        navigator.navigateTo(Detail("1"))
        assertEquals(listOf(Root, Detail("1")), navigator.backStack.toList())
    }

    @Test
    fun navigateToIgnoresDestinationAlreadyOnTop() {
        val navigator = NavigatorReal(Root)
        navigator.navigateTo(Detail("1"))
        navigator.navigateTo(Detail("1"))
        assertEquals(listOf(Root, Detail("1")), navigator.backStack.toList())
    }

    @Test
    fun navigateToPushesDifferentArgumentsOfSameType() {
        val navigator = NavigatorReal(Root)
        navigator.navigateTo(Detail("1"))
        navigator.navigateTo(Detail("2"))
        assertEquals(listOf(Root, Detail("1"), Detail("2")), navigator.backStack.toList())
    }

    @Test
    fun mainNavigationReplacesWholeStack() {
        val navigator = NavigatorReal(Root)
        navigator.navigateTo(Detail("1"))
        navigator.navigateTo(Detail("2"))
        navigator.mainNavigation(Other)
        assertEquals(listOf<NavKey>(Other), navigator.backStack.toList())
    }

    @Test
    fun popBackStackRemovesTopAndReturnsTrue() {
        val navigator = NavigatorReal(Root)
        navigator.navigateTo(Detail("1"))
        assertTrue(navigator.popBackStack())
        assertEquals(listOf<NavKey>(Root), navigator.backStack.toList())
    }

    @Test
    fun popBackStackAtRootIsNoOpAndReturnsFalse() {
        val navigator = NavigatorReal(Root)
        assertFalse(navigator.popBackStack())
        assertEquals(listOf<NavKey>(Root), navigator.backStack.toList())
    }
}
