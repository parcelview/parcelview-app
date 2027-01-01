package dev.parcelview.feature.auth.impl.data.repository

import dev.parcelview.core.common.error.DataError
import dev.parcelview.core.common.result.EmptyResult
import dev.parcelview.core.common.result.onSuccess
import dev.parcelview.feature.auth.account.AccountRepository
import dev.parcelview.feature.auth.impl.data.remote.AuthRemoteDataSource
import dev.parcelview.feature.auth.impl.data.session.SessionStore

class AccountRepositoryReal(
    private val remote: AuthRemoteDataSource,
    private val store: SessionStore,
) : AccountRepository {

    override suspend fun deleteAccount(): EmptyResult<DataError.Network> =
        remote.deleteCurrentUser().onSuccess { store.end() }
}
