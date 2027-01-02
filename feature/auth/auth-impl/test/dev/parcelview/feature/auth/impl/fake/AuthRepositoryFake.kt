package dev.parcelview.feature.auth.impl.fake

import dev.parcelview.core.common.result.EmptyResult
import dev.parcelview.core.common.result.Result
import dev.parcelview.feature.auth.impl.domain.error.AuthError
import dev.parcelview.feature.auth.impl.domain.model.Credential
import dev.parcelview.feature.auth.impl.domain.repository.AuthRepository

internal class AuthRepositoryFake : AuthRepository {
    var result: EmptyResult<AuthError> = Result.Success(Unit)
    val signIns = mutableListOf<Credential>()
    val createdAccounts = mutableListOf<Pair<String, String>>()

    override suspend fun signIn(credential: Credential): EmptyResult<AuthError> = result.also { signIns += credential }

    override suspend fun createAccount(email: String, password: String): EmptyResult<AuthError> =
        result.also { createdAccounts += email to password }
}
