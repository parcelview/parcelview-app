package dev.parcelview.feature.auth.impl.data.local

import dev.parcelview.core.network.auth.AuthTokens
import dev.parcelview.core.storage.secure.SecureStore
import dev.parcelview.feature.auth.session.User
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** One JSON entry in [SecureStore]. Unreadable data (e.g. an older format) is dropped. */
class SessionLocalDataSourceReal(private val secureStore: SecureStore) : SessionLocalDataSource {

    override suspend fun load(): StoredSession? {
        val stored = secureStore.get(KEY) ?: return null
        return runCatching { json.decodeFromString<StoredSessionDto>(stored).toStoredSession() }
            .getOrElse {
                secureStore.remove(KEY)
                null
            }
    }

    override suspend fun save(session: StoredSession) {
        secureStore.put(KEY, json.encodeToString(session.toDto()))
    }

    override suspend fun clear() {
        secureStore.remove(KEY)
    }

    @Serializable
    private data class StoredSessionDto(
        val apiBaseUrl: String,
        val accessToken: String,
        val refreshToken: String,
        val userId: String,
        val email: String,
    )

    private fun StoredSessionDto.toStoredSession() =
        StoredSession(apiBaseUrl, AuthTokens(accessToken, refreshToken), User(userId, email))

    private fun StoredSession.toDto() =
        StoredSessionDto(apiBaseUrl, tokens.accessToken, tokens.refreshToken, user.id, user.email)

    private companion object {
        const val KEY = "auth.session"
        val json = Json { ignoreUnknownKeys = true }
    }
}
