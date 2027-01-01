package dev.parcelview.core.storage.di

import com.russhwolf.settings.NSUserDefaultsSettings
import dev.parcelview.core.storage.preferences.PreferencesStore
import dev.parcelview.core.storage.preferences.PreferencesStoreReal
import dev.parcelview.core.storage.secure.SecureStore
import dev.parcelview.core.storage.secure.SecureStoreReal
import org.koin.core.module.Module
import org.koin.dsl.module
import platform.Foundation.NSUserDefaults

internal actual val platformStorageModule: Module = module {
    single<PreferencesStore> { PreferencesStoreReal(NSUserDefaultsSettings(NSUserDefaults.standardUserDefaults)) }
    single<SecureStore> { SecureStoreReal(service = "dev.parcelview.secure") }
}
