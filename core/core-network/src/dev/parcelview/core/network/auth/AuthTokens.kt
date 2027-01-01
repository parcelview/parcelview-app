package dev.parcelview.core.network.auth

/** The session's ParcelView tokens. [toString] hides them so they never end up in logs. */
data class AuthTokens(val accessToken: String, val refreshToken: String) {
    override fun toString(): String = "AuthTokens(***)"
}
