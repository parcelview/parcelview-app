package dev.parcelview.app

import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import dev.parcelview.app.navigation.Tab
import dev.parcelview.app.navigation.requiredRoot
import dev.parcelview.core.ui.ParcelViewTheme
import dev.parcelview.feature.auth.session.SessionRepository
import dev.parcelview.feature.auth.session.SessionState
import dev.parcelview.feature.navigation.EntryProviderInstaller
import dev.parcelview.feature.navigation.Navigator
import org.koin.compose.getKoin
import org.koin.compose.koinInject

@Composable
fun App() {
    ParcelViewTheme {
        val navigator: Navigator = koinInject()
        val sessionRepository: SessionRepository = koinInject()
        val session by sessionRepository.session.collectAsState()
        val root = navigator.backStack.first()
        val requiredRoot = requiredRoot(session, root)

        // Sign-in, sign-out and an ended session all navigate here, from the session state.
        LaunchedEffect(requiredRoot) {
            requiredRoot?.let(navigator::mainNavigation)
        }

        if (session == SessionState.Restoring || requiredRoot != null) {
            Splash()
        } else {
            AppContent(navigator, currentTab = Tab.forRoot(root))
        }
    }
}

/** Shown while the stored session is read (a local read, so briefly) or the root is being swapped. */
@Composable
private fun Splash() {
    Surface(modifier = Modifier.fillMaxSize()) { Box(Modifier.fillMaxSize()) }
}

@Composable
private fun AppContent(navigator: Navigator, currentTab: Tab?) {
    val koin = getKoin()
    val installers = remember { koin.getAll<EntryProviderInstaller>() }

    Scaffold(
        bottomBar = {
            // Only on tab roots: the auth screens have no bottom bar.
            if (currentTab != null) {
                NavigationBar {
                    Tab.entries.forEach { tab ->
                        NavigationBarItem(
                            selected = currentTab == tab,
                            onClick = { navigator.mainNavigation(tab.root) },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label) },
                        )
                    }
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
