package dev.parcelview.core.testing.storage

import dev.parcelview.core.storage.preferences.PreferencesStore

/** In-memory [PreferencesStore]. [values] is exposed so tests can seed and inspect what was stored. */
class PreferencesStoreFake(initial: Map<String, String> = emptyMap()) : PreferencesStore {
    val values: MutableMap<String, String> = initial.toMutableMap()

    override fun getString(key: String): String? = values[key]
    override fun putString(key: String, value: String) { values[key] = value }
    override fun remove(key: String) { values.remove(key) }
}
