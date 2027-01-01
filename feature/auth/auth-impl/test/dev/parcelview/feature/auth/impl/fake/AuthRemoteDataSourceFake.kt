package dev.parcelview.feature.auth.impl.fake

import dev.parcelview.core.common.error.DataError
import dev.parcelview.core.common.result.EmptyResult
import dev.parcelview.core.common.result.Result
import dev.parcelview.core.network.auth.AuthTokens
import dev.parcelview.feature.auth.impl.data.remote.AuthRemoteDataSource
import dev.parcelview.feature.auth.session.User

/** Scriptable [AuthRemoteDataSource]; [calls] records every call in order. */
internal class AuthRemoteDataSourceFake : AuthRemoteDataSource {
    var loginResult: Result<AuthTokens, DataError.Network> = Result.Success(TOKENS_1)
    var registerResult: Result<AuthTokens, DataError.Network> = Result.Success(TOKENS_1)
    var refreshResult: Result<AuthTokens, DataError.Network> = Result.Success(TOKENS_2)
    var userResult: Result<User, DataError.Network> = Result.Success(USER)
    var deleteResult: EmptyResult<DataError.Network> = Result.Success(Unit)
    val calls = mutableListOf<String>()

    override suspend fun register(email: String, password: String) = registerResult.also { calls += "register $email" }
    override suspend fun login(email: String, password: String) = loginResult.also { calls += "login $email" }
    override suspend fun refresh(refreshToken: String) = refreshResult.also { calls += "refresh $refreshToken" }
    override suspend fun logout(refreshToken: String): EmptyResult<DataError.Network> =
        Result.Success(Unit).also { calls += "logout $refreshToken" }
    override suspend fun fetchCurrentUser() = userResult.also { calls += "me" }
    override suspend fun deleteCurrentUser() = deleteResult.also { calls += "delete" }

    companion object {
        val TOKENS_1 = AuthTokens("access-1", "refresh-1")
        val TOKENS_2 = AuthTokens("access-2", "refresh-2")
        val USER = User("user-1", "me@example.com")
    }
}
