package dev.parcelview.core.storage.di

import dev.parcelview.core.storage.preferences.PreferencesStore
import dev.parcelview.core.storage.secure.SecureStore
import org.koin.core.module.Module
import org.koin.dsl.module

/** Binds [SecureStore] and [PreferencesStore] to this platform's implementations. */
val coreStorageModule: Module = module {
    includes(platformStorageModule)
}

internal expect val platformStorageModule: Module

