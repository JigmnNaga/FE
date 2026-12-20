package com.jigmnnaga.data.remote.dto

import kotlinx.serialization.Serializable

@Serializable
data class DeviceTokenRequestDto(
    val token: String,
    val platform: String = "ANDROID"
)
