package dev.parcelview.core.storage.secure

import com.russhwolf.settings.ExperimentalSettingsImplementation
import com.russhwolf.settings.KeychainSettings

/** iOS [SecureStore]: items in the Keychain, under [service]. */
@OptIn(ExperimentalSettingsImplementation::class)
internal class SecureStoreReal(service: String) : SecureStore {
    private val keychain = KeychainSettings(service = service)

    override suspend fun get(key: String): String? = keychain.getStringOrNull(key)
    override suspend fun put(key: String, value: String) = keychain.putString(key, value)
    override suspend fun remove(key: String) = keychain.remove(key)
}
