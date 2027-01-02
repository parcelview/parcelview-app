package dev.parcelview.feature.auth.impl.data.remote

import dev.parcelview.core.common.error.DataError
import dev.parcelview.core.common.result.EmptyResult
import dev.parcelview.core.common.result.Result
import dev.parcelview.core.common.result.map
import dev.parcelview.core.network.api.ApiClient
import dev.parcelview.core.network.api.ApiRoute
import dev.parcelview.core.network.auth.AuthTokens
import dev.parcelview.feature.auth.impl.data.remote.dto.CredentialsRequestDto
import dev.parcelview.feature.auth.impl.data.remote.dto.MeResponseDto
import dev.parcelview.feature.auth.impl.data.remote.dto.RefreshRequestDto
import dev.parcelview.feature.auth.impl.data.remote.dto.TokenResponseDto
import dev.parcelview.feature.auth.impl.data.remote.dto.toAuthTokens
import dev.parcelview.feature.auth.impl.data.remote.dto.toUser
import dev.parcelview.feature.auth.session.User

/** Over [ApiClient]. The `/v1/auth/...` endpoints are public: sent unauthenticated. */
class AuthRemoteDataSourceReal(private val api: ApiClient) : AuthRemoteDataSource {

    override suspend fun register(email: String, password: String): Result<AuthTokens, DataError.Network> =
        api.post<CredentialsRequestDto, TokenResponseDto>(REGISTER, CredentialsRequestDto(email, password), authenticated = false)
            .map { it.toAuthTokens() }

    override suspend fun login(email: String, password: String): Result<AuthTokens, DataError.Network> =
        api.post<CredentialsRequestDto, TokenResponseDto>(LOGIN, CredentialsRequestDto(email, password), authenticated = false)
            .map { it.toAuthTokens() }

    override suspend fun refresh(refreshToken: String): Result<AuthTokens, DataError.Network> =
        api.post<RefreshRequestDto, TokenResponseDto>(REFRESH, RefreshRequestDto(refreshToken), authenticated = false)
            .map { it.toAuthTokens() }

    override suspend fun logout(refreshToken: String): EmptyResult<DataError.Network> =
        api.post<RefreshRequestDto, Unit>(LOGOUT, RefreshRequestDto(refreshToken), authenticated = false)

    override suspend fun fetchCurrentUser(): Result<User, DataError.Network> =
        api.get<MeResponseDto>(ME).map { it.toUser() }

    override suspend fun deleteCurrentUser(): EmptyResult<DataError.Network> = api.delete<Unit>(ME)

    private companion object {
        val REGISTER = ApiRoute("/v1/auth/register")
        val LOGIN = ApiRoute("/v1/auth/login")
        val REFRESH = ApiRoute("/v1/auth/refresh")
        val LOGOUT = ApiRoute("/v1/auth/logout")
        val ME = ApiRoute("/v1/me")
    }
}
