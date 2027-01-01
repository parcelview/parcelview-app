package dev.parcelview.core.storage.di

import com.russhwolf.settings.StorageSettings
import kotlinx.browser.localStorage
import dev.parcelview.core.storage.preferences.PreferencesStore
import dev.parcelview.core.storage.preferences.PreferencesStoreReal
import dev.parcelview.core.storage.secure.SecureStore
import dev.parcelview.core.storage.secure.SecureStoreReal
import org.koin.core.module.Module
import org.koin.dsl.module

internal actual val platformStorageModule: Module = module {
    single<PreferencesStore> { PreferencesStoreReal(StorageSettings(localStorage)) }
    single<SecureStore> { SecureStoreReal() }
}
