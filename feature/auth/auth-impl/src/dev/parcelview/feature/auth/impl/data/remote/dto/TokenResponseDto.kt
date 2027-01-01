package dev.parcelview.feature.auth.impl.data.remote.dto

import dev.parcelview.core.network.auth.AuthTokens
import kotlinx.serialization.Serializable

/** `expiresIn` and `tokenType` are ignored: tokens are refreshed when the server answers 401. */
@Serializable
internal data class TokenResponseDto(val accessToken: String, val refreshToken: String)

internal fun TokenResponseDto.toAuthTokens() = AuthTokens(accessToken = accessToken, refreshToken = refreshToken)
