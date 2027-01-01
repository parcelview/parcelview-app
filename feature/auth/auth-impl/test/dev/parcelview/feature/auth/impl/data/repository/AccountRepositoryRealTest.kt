package dev.parcelview.feature.auth.impl.data.repository

import dev.parcelview.core.common.error.DataError
import dev.parcelview.core.common.result.Result
import dev.parcelview.core.network.server.ServerConfig
import dev.parcelview.core.testing.network.ServerConfigRepositoryFake
import dev.parcelview.core.testing.storage.SecureStoreFake
import dev.parcelview.feature.auth.impl.data.local.SessionLocalDataSourceReal
import dev.parcelview.feature.auth.impl.data.local.StoredSession
import dev.parcelview.feature.auth.impl.data.session.SessionStore
import dev.parcelview.feature.auth.impl.fake.AuthRemoteDataSourceFake
import dev.parcelview.feature.auth.impl.fake.AuthRemoteDataSourceFake.Companion.TOKENS_1
import dev.parcelview.feature.auth.impl.fake.AuthRemoteDataSourceFake.Companion.USER
import dev.parcelview.feature.auth.session.SessionState
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class AccountRepositoryRealTest {

    private val remote = AuthRemoteDataSourceFake()

    @Test
    fun deleteSignsOutOnSuccessOnly() = runTest {
        val local = SessionLocalDataSourceReal(SecureStoreFake())
        local.save(StoredSession(ServerConfig.Cloud.apiBaseUrl, TOKENS_1, USER))
        val store = SessionStore(local, ServerConfigRepositoryFake(), backgroundScope)
        runCurrent()
        val repository = AccountRepositoryReal(remote, store)

        remote.deleteResult = Result.Failure(DataError.Network.Unreachable)
        assertEquals(Result.Failure(DataError.Network.Unreachable), repository.deleteAccount())
        assertEquals(SessionState.SignedIn(USER), store.state.value)

        remote.deleteResult = Result.Success(Unit)
        assertEquals(Result.Success(Unit), repository.deleteAccount())
        assertEquals(SessionState.SignedOut, store.state.value)
    }
}
