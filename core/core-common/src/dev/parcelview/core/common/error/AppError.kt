package dev.parcelview.core.common.error

/**
 * Marker for every typed error in the app: [DataError] for data access, and feature-specific
 * types (e.g. an auth feature's `AuthError`) for business rules. Named `AppError` rather than
 * `Error` so it never shadows [kotlin.Error].
 */
interface AppError
