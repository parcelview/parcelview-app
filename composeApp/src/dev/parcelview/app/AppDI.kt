package dev.parcelview.app

import dev.parcelview.feature.navigation.wiring.navigationModule
import dev.parcelview.feature.parcels.ParcelsList
import dev.parcelview.feature.parcels.wiring.parcelsModule
import dev.parcelview.feature.scanner.wiring.scannerModule
import dev.parcelview.feature.settings.wiring.settingsModule
import org.koin.core.context.startKoin
import org.koin.dsl.KoinAppDeclaration
import org.koin.mp.KoinPlatform

/**
 * Starts Koin with every feature's wiring module. Safe to call more than once: later calls are
 * ignored, because a platform entry point can be created several times per process (Activity
 * recreation, a new UIViewController). Android calls it from ParcelViewApplication.
 *
 * @param config platform-specific setup, e.g. `androidContext(...)` on Android.
 */
fun initKoin(config: KoinAppDeclaration = {}) {
    if (KoinPlatform.getKoinOrNull() != null) return
    startKoin {
        config()
        modules(
            // TEMPORARY: the authentication feature will decide the start destination (login vs home).
            navigationModule(startDestination = ParcelsList),
            parcelsModule,
            scannerModule,
            settingsModule,
        )
    }
}
