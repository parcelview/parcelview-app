package dev.parcelview.core.storage.secure

/**
 * Web [SecureStore]: in memory only. Browser storage (`localStorage`) is readable by any script
 * on the page, so secrets are not persisted; a page reload signs the user out.
 */
internal class SecureStoreReal : SecureStore {
    private val values = mutableMapOf<String, String>()

    override suspend fun get(key: String): String? = values[key]
    override suspend fun put(key: String, value: String) { values[key] = value }
    override suspend fun remove(key: String) { values.remove(key) }
}
