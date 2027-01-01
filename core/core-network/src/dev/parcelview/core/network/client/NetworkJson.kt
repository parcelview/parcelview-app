package dev.parcelview.core.network.client

import kotlinx.serialization.json.Json

/** Tolerant of fields the backend adds later; omits nulls in request bodies. */
internal val NetworkJson = Json {
    ignoreUnknownKeys = true
    explicitNulls = false
}
