package dev.parcelview.feature.auth.impl.domain.error

import dev.parcelview.core.common.error.AppError

enum class EmailError : AppError { INVALID, TOO_LONG }
