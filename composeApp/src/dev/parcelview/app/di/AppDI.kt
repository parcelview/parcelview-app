package dev.parcelview.app.di

import dev.parcelview.core.network.di.coreNetworkModule
import dev.parcelview.core.storage.di.coreStorageModule
import dev.parcelview.feature.auth.navigation.SignIn
import dev.parcelview.feature.auth.wiring.di.authModule
import dev.parcelview.feature.navigation.wiring.navigationModule
import dev.parcelview.feature.parcels.wiring.parcelsModule
import dev.parcelview.feature.scanner.wiring.scannerModule
import dev.parcelview.feature.settings.wiring.settingsModule
import org.koin.core.context.startKoin
import org.koin.dsl.KoinAppDeclaration
import org.koin.mp.KoinPlatform

/**
 * Starts Koin with the core modules and every feature's wiring module. Safe to call more than
 * once: later calls are ignored, because a platform entry point can be created several times per
 * process (Activity recreation, a new UIViewController). Android calls it from ParcelViewApplication.
 *
 * @param config platform-specific setup, e.g. `androidContext(...)` on Android.
 */
fun initKoin(config: KoinAppDeclaration = {}) {
    if (KoinPlatform.getKoinOrNull() != null) return
    startKoin {
        config()
        modules(
            coreStorageModule,
            coreNetworkModule,
            // The session decides the real root once restored (see requiredRoot); App shows a
            // splash until then, so this start destination is never displayed to a signed-in user.
            navigationModule(startDestination = SignIn),
            authModule,
            parcelsModule,
            scannerModule,
            settingsModule,
        )
    }
}
