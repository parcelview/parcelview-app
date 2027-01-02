package dev.parcelview.app.navigation

import dev.parcelview.feature.auth.navigation.CreateAccount
import dev.parcelview.feature.auth.navigation.SignIn
import dev.parcelview.feature.auth.session.SessionState
import dev.parcelview.feature.auth.session.User
import dev.parcelview.feature.parcels.ParcelsList
import dev.parcelview.feature.settings.Settings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SessionRootTest {

    private val signedIn = SessionState.SignedIn(User("u1", "me@example.com"))

    @Test
    fun restoringChangesNothing() {
        assertNull(requiredRoot(SessionState.Restoring, SignIn))
        assertNull(requiredRoot(SessionState.Restoring, ParcelsList))
    }

    @Test
    fun signedOutOnAppScreenGoesToSignIn() {
        assertEquals(SignIn, requiredRoot(SessionState.SignedOut, Settings))
    }

    @Test
    fun signedOutOnAuthScreenStays() {
        assertNull(requiredRoot(SessionState.SignedOut, SignIn))
        assertNull(requiredRoot(SessionState.SignedOut, CreateAccount))
    }

    @Test
    fun signedInOnAuthScreenGoesToSignedInRoot() {
        assertEquals(SignedInRoot, requiredRoot(signedIn, SignIn))
        assertEquals(SignedInRoot, requiredRoot(signedIn, CreateAccount))
    }

    @Test
    fun signedInOnAppScreenStays() {
        assertNull(requiredRoot(signedIn, Settings))
    }
}
