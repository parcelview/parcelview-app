package dev.parcelview.app

import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import dev.parcelview.core.ui.ParcelViewTheme
import dev.parcelview.feature.navigation.EntryProviderInstaller
import dev.parcelview.feature.navigation.Navigator
import dev.parcelview.feature.parcels.ParcelsList
import dev.parcelview.feature.scanner.Scanner
import dev.parcelview.feature.settings.Settings
import org.koin.compose.getKoin
import org.koin.compose.koinInject

/**
 * Bottom-bar tabs. TEMPORARY: the tabs will be reworked once there's a home screen;
 * until then each tab resets the back stack to its root via Navigator.mainNavigation.
 */
private enum class Tab(val root: NavKey, val label: String, val icon: ImageVector) {
    PARCELS(ParcelsList, "Parcels", Icons.AutoMirrored.Filled.List),
    SCANNER(Scanner, "Scanner", Icons.Default.Search),
    SETTINGS(Settings, "Settings", Icons.Default.Settings),
}

@Composable
fun App() {
    ParcelViewTheme {
        val navigator: Navigator = koinInject()
        val koin = getKoin()
        val installers = remember { koin.getAll<EntryProviderInstaller>() }
        val root = navigator.backStack.first()

        Scaffold(
            bottomBar = {
                NavigationBar {
                    Tab.entries.forEach { tab ->
                        NavigationBarItem(
                            selected = root == tab.root,
                            onClick = { navigator.mainNavigation(tab.root) },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label) },
                        )
                    }
                }
            }
        ) { innerPadding ->
            NavDisplay(
                modifier = Modifier.padding(innerPadding),
                backStack = navigator.backStack,
                onBack = { navigator.popBackStack() },
                entryDecorators = listOf(
                    rememberSaveableStateHolderNavEntryDecorator(),
                    rememberViewModelStoreNavEntryDecorator(),
                ),
                entryProvider = entryProvider {
                    installers.forEach { installer -> with(installer) { install() } }
                },
                transitionSpec = {
                    slideInHorizontally(initialOffsetX = { it }) togetherWith
                            slideOutHorizontally(targetOffsetX = { -it })
                },
                popTransitionSpec = {
                    slideInHorizontally(initialOffsetX = { -it }) togetherWith
                            slideOutHorizontally(targetOffsetX = { it })
                },
                predictivePopTransitionSpec = {
                    slideInHorizontally(initialOffsetX = { -it }) togetherWith
                            slideOutHorizontally(targetOffsetX = { it })
                }
            )
        }
    }
}
