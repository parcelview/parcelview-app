package dev.parcelview.core.network.api

import dev.parcelview.core.network.client.ApiRouteTemplate
import io.ktor.http.encodeURLPathPart

/**
 * An API path relative to the server's API base, as a [template] plus its [params], e.g.
 * `ApiRoute("/v1/tracking/{courier}/{trackingNumber}", "courier" to "ups", "trackingNumber" to id)`.
 * The template is what gets recorded (see [ApiRouteTemplate]); [path] holds the real values.
 */
class ApiRoute(val template: String, val params: Map<String, String> = emptyMap()) {

    constructor(template: String, vararg params: Pair<String, String>) : this(template, params.toMap())

    init {
        require(template.startsWith("/")) { "Route template must start with '/': $template" }
    }

    val path: String
        get() = PARAM.replace(template) { match ->
            val name = match.groupValues[1]
            val value = requireNotNull(params[name]) { "Missing value for {$name} in $template" }
            value.encodeURLPathPart()
        }

    override fun toString(): String = template

    private companion object {
        // Both braces escaped: Android's ICU regex engine rejects an unescaped `}`, which the JVM
        // (and so the unit tests) accepts.
        val PARAM = Regex("\\{([^}]+)\\}")
    }
}
