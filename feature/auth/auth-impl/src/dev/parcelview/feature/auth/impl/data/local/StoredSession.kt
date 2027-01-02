package dev.parcelview.feature.auth.impl.data.local

import dev.parcelview.core.network.auth.AuthTokens
import dev.parcelview.feature.auth.session.User

/**
 * A signed-in session as kept on the device. [apiBaseUrl] binds it to the server that issued the
 * tokens: if the selected server differs, the session is dropped rather than sent elsewhere.
 */
data class StoredSession(val apiBaseUrl: String, val tokens: AuthTokens, val user: User)
