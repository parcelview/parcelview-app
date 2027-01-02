package dev.parcelview.core.testing.storage

import dev.parcelview.core.storage.secure.SecureStore

/** In-memory [SecureStore]. [values] is exposed so tests can seed and inspect what was stored. */
class SecureStoreFake(initial: Map<String, String> = emptyMap()) : SecureStore {
    val values: MutableMap<String, String> = initial.toMutableMap()

    override suspend fun get(key: String): String? = values[key]
    override suspend fun put(key: String, value: String) { values[key] = value }
    override suspend fun remove(key: String) { values.remove(key) }
}
