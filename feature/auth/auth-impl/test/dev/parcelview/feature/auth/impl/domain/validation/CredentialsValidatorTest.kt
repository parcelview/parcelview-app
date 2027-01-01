package dev.parcelview.feature.auth.impl.domain.validation

import dev.parcelview.feature.auth.impl.domain.error.EmailError
import dev.parcelview.feature.auth.impl.domain.error.PasswordError
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CredentialsValidatorTest {

    @Test
    fun emailFollowsBackendRules() {
        assertNull(CredentialsValidator.validateEmail(" me@example.com "))
        assertEquals(EmailError.INVALID, CredentialsValidator.validateEmail("me@example"))
        assertEquals(EmailError.INVALID, CredentialsValidator.validateEmail("me @example.com"))
        assertEquals(EmailError.INVALID, CredentialsValidator.validateEmail(""))
        assertEquals(EmailError.TOO_LONG, CredentialsValidator.validateEmail("a".repeat(250) + "@b.com"))
    }

    @Test
    fun passwordMustBe12To128Characters() {
        assertEquals(PasswordError.TOO_SHORT, CredentialsValidator.validatePassword("a".repeat(11)))
        assertNull(CredentialsValidator.validatePassword("a".repeat(12)))
        assertNull(CredentialsValidator.validatePassword("a".repeat(128)))
        assertEquals(PasswordError.TOO_LONG, CredentialsValidator.validatePassword("a".repeat(129)))
    }
}
