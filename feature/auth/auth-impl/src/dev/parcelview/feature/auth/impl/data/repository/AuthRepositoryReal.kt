package dev.parcelview.feature.auth.impl.data.repository

import dev.parcelview.core.common.error.DataError
import dev.parcelview.core.common.result.EmptyResult
import dev.parcelview.core.common.result.Result
import dev.parcelview.core.network.auth.AuthTokens
import dev.parcelview.feature.auth.impl.data.remote.AuthRemoteDataSource
import dev.parcelview.feature.auth.impl.data.session.SessionStore
import dev.parcelview.feature.auth.impl.domain.error.AuthError
import dev.parcelview.feature.auth.impl.domain.model.Credential
import dev.parcelview.feature.auth.impl.domain.repository.AuthRepository

/**
 * Exchanges a [Credential] for tokens, then loads the user (`GET /v1/me`, authenticated with the
 * new tokens) before signing in. If loading the user fails, the half-started session is discarded.
 */
class AuthRepositoryReal(
    private val remote: AuthRemoteDataSource,
    private val store: SessionStore,
) : AuthRepository {

    override suspend fun signIn(credential: Credential): EmptyResult<AuthError> {
        val tokens = when (credential) {
            is Credential.Password -> remote.login(credential.email.trim(), credential.password)
        }
        return startSession(tokens)
    }

    override suspend fun createAccount(email: String, password: String): EmptyResult<AuthError> =
        startSession(remote.register(email.trim(), password))

    private suspend fun startSession(tokens: Result<AuthTokens, DataError.Network>): EmptyResult<AuthError> {
        when (tokens) {
            is Result.Failure -> return Result.Failure(tokens.error.toAuthError())
            is Result.Success -> store.begin(tokens.data)
        }
        return when (val user = remote.fetchCurrentUser()) {
            is Result.Success -> {
                store.complete(user.data)
                Result.Success(Unit)
            }
            is Result.Failure -> {
                store.end()
                Result.Failure(user.error.toAuthError())
            }
        }
    }
}

/** Maps by the API error `code`, the stable contract; never by the message. */
internal fun DataError.Network.toAuthError(): AuthError = when (this) {
    is DataError.Network.Http -> when (code) {
        "INVALID_CREDENTIALS" -> AuthError.INVALID_CREDENTIALS
        "EMAIL_ALREADY_REGISTERED" -> AuthError.EMAIL_ALREADY_REGISTERED
        "INVALID_REGISTRATION" -> AuthError.INVALID_REGISTRATION
        else -> if (status >= 500) AuthError.SERVER_ERROR else AuthError.UNKNOWN
    }
    DataError.Network.Unreachable -> AuthError.UNREACHABLE
    DataError.Network.Timeout -> AuthError.TIMEOUT
    DataError.Network.Serialization, DataError.Network.Unknown -> AuthError.UNKNOWN
}
