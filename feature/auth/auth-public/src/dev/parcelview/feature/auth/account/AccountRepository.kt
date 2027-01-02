package dev.parcelview.feature.auth.account

import dev.parcelview.core.common.error.DataError
import dev.parcelview.core.common.result.EmptyResult

/**
 * Operations on the signed-in user's account. Separate from the session: account management
 * (change password, linked sign-in methods) will grow here.
 */
interface AccountRepository {
    /**
     * Permanently deletes the account and its saved parcels on the server, then signs out.
     * Needs the network; on failure the account and session are left as they were.
     */
    suspend fun deleteAccount(): EmptyResult<DataError.Network>
}
