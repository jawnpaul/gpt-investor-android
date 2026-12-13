package com.thejawnpaul.gptinvestor.features.authentication.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class User(
    @SerialName("email") val email: String? = null,
    @SerialName("uid") val uid: String? = null,
    @SerialName("name") val name: String? = null
)
