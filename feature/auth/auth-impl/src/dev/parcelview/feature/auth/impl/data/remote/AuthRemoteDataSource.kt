package dev.parcelview.feature.auth.impl.data.remote

import dev.parcelview.core.common.error.DataError
import dev.parcelview.core.common.result.EmptyResult
import dev.parcelview.core.common.result.Result
import dev.parcelview.core.network.auth.AuthTokens
import dev.parcelview.feature.auth.session.User

/** The backend's auth and account endpoints (`/v1/auth/...`, `/v1/me`). */
interface AuthRemoteDataSource {
    suspend fun register(email: String, password: String): Result<AuthTokens, DataError.Network>
    suspend fun login(email: String, password: String): Result<AuthTokens, DataError.Network>
    suspend fun refresh(refreshToken: String): Result<AuthTokens, DataError.Network>

    /** Revokes the session's whole token family. An unknown token is ignored by the server. */
    suspend fun logout(refreshToken: String): EmptyResult<DataError.Network>

    suspend fun fetchCurrentUser(): Result<User, DataError.Network>
    suspend fun deleteCurrentUser(): EmptyResult<DataError.Network>
}
