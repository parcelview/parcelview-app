package dev.parcelview.core.storage.di

import android.content.Context
import com.russhwolf.settings.SharedPreferencesSettings
import dev.parcelview.core.storage.preferences.PreferencesStore
import dev.parcelview.core.storage.preferences.PreferencesStoreReal
import dev.parcelview.core.storage.secure.SecureStore
import dev.parcelview.core.storage.secure.SecureStoreReal
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module

internal actual val platformStorageModule: Module = module {
    single<PreferencesStore> {
        val prefs = androidContext().getSharedPreferences("dev.parcelview.preferences", Context.MODE_PRIVATE)
        PreferencesStoreReal(SharedPreferencesSettings(prefs))
    }
    single<SecureStore> {
        SecureStoreReal(
            prefs = androidContext().getSharedPreferences("dev.parcelview.secure", Context.MODE_PRIVATE),
            keyAlias = "dev.parcelview.secure-store",
        )
    }
}
