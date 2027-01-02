package dev.parcelview.feature.auth.impl.data.remote.dto

import kotlinx.serialization.Serializable

@Serializable
internal data class RefreshRequestDto(val refreshToken: String)
