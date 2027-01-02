package dev.parcelview.core.network.client

import dev.parcelview.core.network.api.ApiClient
import io.ktor.http.HttpHeaders
import io.ktor.util.AttributeKey

/**
 * The route template of an API request, e.g. `/v1/tracking/{courier}/{trackingNumber}`, set by
 * [ApiClient] on every request. Safe to record; the real URL is not.
 */
val ApiRouteTemplate: AttributeKey<String> = AttributeKey("ParcelViewApiRouteTemplate")

/** Headers that carry credentials. Never log, record or send them anywhere. */
val SensitiveHeaders: Set<String> = setOf(HttpHeaders.Authorization, HttpHeaders.Cookie, HttpHeaders.SetCookie)
