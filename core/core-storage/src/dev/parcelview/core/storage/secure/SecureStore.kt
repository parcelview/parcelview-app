package dev.parcelview.core.storage.secure

import dev.parcelview.core.storage.preferences.PreferencesStore

/**
 * Key-value storage for secrets such as auth tokens, encrypted or kept in the platform's secure
 * storage (Android Keystore, iOS Keychain). On web it is in memory only, so secrets don't survive
 * a page reload.
 *
 * For non-secret settings use [PreferencesStore].
 */
interface SecureStore {
    suspend fun get(key: String): String?
    suspend fun put(key: String, value: String)
    suspend fun remove(key: String)
}
