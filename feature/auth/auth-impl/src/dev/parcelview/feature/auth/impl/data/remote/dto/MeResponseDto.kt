package dev.parcelview.feature.auth.impl.data.remote.dto

import dev.parcelview.feature.auth.session.User
import kotlinx.serialization.Serializable

@Serializable
internal data class MeResponseDto(val id: String, val email: String)

internal fun MeResponseDto.toUser() = User(id = id, email = email)
