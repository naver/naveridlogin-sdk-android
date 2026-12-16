package com.navercorp.nid.oauth.data.dto

import androidx.annotation.Keep
import com.google.gson.annotations.SerializedName

@Keep
data class NidOAuthResponse(
    @SerializedName("access_token")
    val accessToken: String?,
    @SerializedName("token_type")
    val tokenType: String?,
    @SerializedName("expires_in")
    val expiresInString: String?,
    @SerializedName("id_token")
    val idToken: String? = null,
    @SerializedName("error")
    val error: String?,
    @SerializedName("error_description")
    val errorDescription: String?,
)
