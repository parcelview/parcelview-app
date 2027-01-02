package dev.parcelview.feature.auth.impl.data.local

/** Persists the signed-in session across app restarts, in secure storage. */
interface SessionLocalDataSource {
    /** The stored session, or `null` if there is none or it can't be read. */
    suspend fun load(): StoredSession?
    suspend fun save(session: StoredSession)
    suspend fun clear()
}
