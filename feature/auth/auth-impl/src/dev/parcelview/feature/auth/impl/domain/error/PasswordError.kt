package dev.parcelview.feature.auth.impl.domain.error

import dev.parcelview.core.common.error.AppError

enum class PasswordError : AppError { TOO_SHORT, TOO_LONG }
