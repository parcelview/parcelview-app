package dev.parcelview.feature.auth.impl.domain.repository

import dev.parcelview.core.common.result.EmptyResult
import dev.parcelview.feature.auth.impl.domain.error.AuthError
import dev.parcelview.feature.auth.impl.domain.model.Credential

/** Starts a session. On success the session becomes SignedIn and the app leaves the auth screens. */
interface AuthRepository {
    suspend fun signIn(credential: Credential): EmptyResult<AuthError>

    suspend fun createAccount(email: String, password: String): EmptyResult<AuthError>
}
