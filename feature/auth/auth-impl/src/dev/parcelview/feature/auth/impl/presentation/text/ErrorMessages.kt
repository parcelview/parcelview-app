package dev.parcelview.feature.auth.impl.presentation.text

import androidx.compose.runtime.Composable
import auth_impl.generated.resources.Res
import auth_impl.generated.resources.auth_error_email_invalid
import auth_impl.generated.resources.auth_error_email_taken
import auth_impl.generated.resources.auth_error_email_too_long
import auth_impl.generated.resources.auth_error_invalid_credentials
import auth_impl.generated.resources.auth_error_invalid_registration
import auth_impl.generated.resources.auth_error_password_too_long
import auth_impl.generated.resources.auth_error_password_too_short
import auth_impl.generated.resources.auth_error_server
import auth_impl.generated.resources.auth_error_timeout
import auth_impl.generated.resources.auth_error_unknown
import auth_impl.generated.resources.auth_error_unreachable
import auth_impl.generated.resources.auth_server_error_blank
import auth_impl.generated.resources.auth_server_error_insecure
import auth_impl.generated.resources.auth_server_error_invalid
import auth_impl.generated.resources.auth_server_error_not_parcelview
import auth_impl.generated.resources.auth_server_error_unreachable
import dev.parcelview.feature.auth.impl.domain.error.AuthError
import dev.parcelview.feature.auth.impl.domain.error.EmailError
import dev.parcelview.feature.auth.impl.domain.error.PasswordError
import dev.parcelview.feature.auth.impl.domain.validation.CredentialsValidator
import dev.parcelview.feature.auth.impl.presentation.server.ServerError
import org.jetbrains.compose.resources.stringResource

/** User-facing text for each error. ViewModels expose error types; only the UI turns them into text. */
@Composable
internal fun AuthError.message(): String = stringResource(
    when (this) {
        AuthError.INVALID_CREDENTIALS -> Res.string.auth_error_invalid_credentials
        AuthError.EMAIL_ALREADY_REGISTERED -> Res.string.auth_error_email_taken
        AuthError.INVALID_REGISTRATION -> Res.string.auth_error_invalid_registration
        AuthError.UNREACHABLE -> Res.string.auth_error_unreachable
        AuthError.TIMEOUT -> Res.string.auth_error_timeout
        AuthError.SERVER_ERROR -> Res.string.auth_error_server
        AuthError.UNKNOWN -> Res.string.auth_error_unknown
    },
)

@Composable
internal fun EmailError.message(): String = stringResource(
    when (this) {
        EmailError.INVALID -> Res.string.auth_error_email_invalid
        EmailError.TOO_LONG -> Res.string.auth_error_email_too_long
    },
)

@Composable
internal fun PasswordError.message(): String = when (this) {
    PasswordError.TOO_SHORT -> stringResource(Res.string.auth_error_password_too_short, CredentialsValidator.PASSWORD_MIN_LENGTH)
    PasswordError.TOO_LONG -> stringResource(Res.string.auth_error_password_too_long, CredentialsValidator.PASSWORD_MAX_LENGTH)
}

@Composable
internal fun ServerError.message(): String = stringResource(
    when (this) {
        ServerError.BLANK -> Res.string.auth_server_error_blank
        ServerError.INVALID -> Res.string.auth_server_error_invalid
        ServerError.INSECURE -> Res.string.auth_server_error_insecure
        ServerError.UNREACHABLE -> Res.string.auth_server_error_unreachable
        ServerError.NOT_PARCELVIEW -> Res.string.auth_server_error_not_parcelview
    },
)
