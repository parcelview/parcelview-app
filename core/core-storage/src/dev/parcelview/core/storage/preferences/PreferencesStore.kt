package dev.parcelview.core.storage.preferences

import dev.parcelview.core.storage.secure.SecureStore

/**
 * Plain, unencrypted key-value storage for non-secret settings (e.g. the selected server).
 * Synchronous, so a value can seed a `StateFlow` at startup. Never store secrets here: use
 * [SecureStore].
 */
interface PreferencesStore {
    fun getString(key: String): String?
    fun putString(key: String, value: String)
    fun remove(key: String)
}
