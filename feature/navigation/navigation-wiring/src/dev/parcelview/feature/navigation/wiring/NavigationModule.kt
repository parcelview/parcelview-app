package dev.parcelview.feature.navigation.wiring

import androidx.navigation3.runtime.NavKey
import dev.parcelview.feature.navigation.Navigator
import dev.parcelview.feature.navigation.impl.NavigatorReal
import org.koin.dsl.module

/** Provides the app-wide [Navigator] singleton, starting at [startDestination]. */
fun navigationModule(startDestination: NavKey) = module {
    single<Navigator> { NavigatorReal(startDestination) }
}
