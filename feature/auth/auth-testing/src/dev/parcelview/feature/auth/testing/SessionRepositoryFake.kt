package dev.parcelview.feature.auth.testing

import dev.parcelview.feature.auth.session.SessionRepository
import dev.parcelview.feature.auth.session.SessionState
import kotlinx.coroutines.flow.MutableStateFlow

/** [SessionRepository] whose [session] tests set directly. [signOut] moves it to SignedOut. */
class SessionRepositoryFake(initial: SessionState = SessionState.SignedOut) : SessionRepository {
    override val session: MutableStateFlow<SessionState> = MutableStateFlow(initial)
    var signOutCalls: Int = 0
        private set

    override suspend fun signOut() {
        signOutCalls++
        session.value = SessionState.SignedOut
    }
}
