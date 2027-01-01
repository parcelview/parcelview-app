package dev.parcelview.core.storage.preferences

import com.russhwolf.settings.Settings

/** [PreferencesStore] over multiplatform-settings; each platform supplies its [Settings] backend. */
internal class PreferencesStoreReal(private val settings: Settings) : PreferencesStore {
    override fun getString(key: String): String? = settings.getStringOrNull(key)
    override fun putString(key: String, value: String) = settings.putString(key, value)
    override fun remove(key: String) = settings.remove(key)
}
