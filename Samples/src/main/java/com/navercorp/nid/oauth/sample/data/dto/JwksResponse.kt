package com.navercorp.nid.oauth.sample.data.dto

import androidx.annotation.Keep
import com.google.gson.annotations.SerializedName

@Keep
data class JwksResponse(
    @SerializedName("keys")
    val keys: List<JwkDto>?,
)

@Keep
data class JwkDto(
    @SerializedName("kid")
    val kid: String?,
    @SerializedName("n")
    val modulus: String?,
    @SerializedName("e")
    val exponent: String?,
)
