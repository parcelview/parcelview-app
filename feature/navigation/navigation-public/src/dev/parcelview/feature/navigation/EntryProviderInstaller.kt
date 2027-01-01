package dev.parcelview.feature.navigation

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import org.koin.core.module.Module
import org.koin.core.qualifier.named

/**
 * Registers a feature's screens for its NavKeys. Each feature's wiring module provides one via
 * [navigationEntries]; the app collects all of them from Koin and installs them into NavDisplay.
 */
fun interface EntryProviderInstaller {
    fun EntryProviderScope<NavKey>.install()
}

/**
 * Registers this feature's navigation entries in Koin, the Koin equivalent of a Hilt @IntoSet
 * binding. [feature] must be unique per feature (it is the Koin qualifier): pass the feature's
 * `<Feature>NavKey.FEATURE_NAME` constant, never a string literal.
 *
 * ```
 * val parcelsModule = module {
 *     navigationEntries(ParcelsNavKey.FEATURE_NAME) {
 *         entry<ParcelsList> { ParcelsListScreen() }
 *     }
 * }
 * ```
 */
fun Module.navigationEntries(feature: String, entries: EntryProviderScope<NavKey>.() -> Unit) {
    single<EntryProviderInstaller>(named("navigation-entries:$feature")) {
        EntryProviderInstaller { entries() }
    }
}
