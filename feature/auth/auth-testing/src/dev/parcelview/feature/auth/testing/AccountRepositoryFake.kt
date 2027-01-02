package dev.parcelview.feature.auth.testing

import dev.parcelview.core.common.error.DataError
import dev.parcelview.core.common.result.EmptyResult
import dev.parcelview.core.common.result.Result
import dev.parcelview.feature.auth.account.AccountRepository
import dev.parcelview.feature.auth.session.SessionState

/**
 * [AccountRepository] returning [deleteResult]. On success it signs [session] out, like the real
 * one, when a [SessionRepositoryFake] is given.
 */
class AccountRepositoryFake(
    var deleteResult: EmptyResult<DataError.Network> = Result.Success(Unit),
    private val session: SessionRepositoryFake? = null,
) : AccountRepository {
    var deleteCalls: Int = 0
        private set

    override suspend fun deleteAccount(): EmptyResult<DataError.Network> {
        deleteCalls++
        if (deleteResult is Result.Success) session?.session?.value = SessionState.SignedOut
        return deleteResult
    }
}
