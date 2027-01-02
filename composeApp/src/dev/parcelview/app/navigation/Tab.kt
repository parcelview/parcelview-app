package dev.parcelview.app.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation3.runtime.NavKey
import dev.parcelview.feature.parcels.ParcelsList
import dev.parcelview.feature.scanner.Scanner
import dev.parcelview.feature.settings.Settings

/**
 * Bottom-bar tabs. TEMPORARY: the tabs will be reworked once there's a home screen;
 * until then each tab resets the back stack to its root via Navigator.mainNavigation.
 */
internal enum class Tab(val root: NavKey, val label: String, val icon: ImageVector) {
    PARCELS(ParcelsList, "Parcels", Icons.AutoMirrored.Filled.List),
    SCANNER(Scanner, "Scanner", Icons.Default.Search),
    SETTINGS(Settings, "Settings", Icons.Default.Settings);

    companion object {
        /** The tab whose root is [root], or null (e.g. the auth screens, which show no bottom bar). */
        fun forRoot(root: NavKey): Tab? = entries.find { it.root == root }
    }
}
