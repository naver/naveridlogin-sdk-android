package com.navercorp.nid.oauth.domain.repository

import com.navercorp.nid.oauth.domain.vo.DisconnectResult
import com.navercorp.nid.oauth.domain.vo.LastErrorInfo
import com.navercorp.nid.oauth.domain.vo.NidOAuth

internal interface OAuthRepository {
    suspend fun requestAccessToken(
        clientId: String,
        code: String,
        codeVerifier: String,
        redirectUri: String,
    ): NidOAuth

    suspend fun requestRevokeToken(
        clientId: String,
        accessToken: String,
    ): DisconnectResult

    suspend fun saveOAuthResult(oauthResult: NidOAuth)

    suspend fun saveAccessToken(token: String?)

    fun getAccessToken(): String?

    suspend fun saveAccessTokenExpiresAt(expiresAt: Long)

    fun getAccessTokenExpiresAt(): Long

    suspend fun saveTokenType(tokenType: String?)

    fun getTokenType(): String?

    suspend fun saveLastErrorInfo(
        code: String?,
        desc: String?,
    )

    fun getLastErrorInfo(): LastErrorInfo

    suspend fun saveClientId(clientId: String?)

    fun getClientId(): String?

    suspend fun saveClientName(clientName: String?)

    fun getClientName(): String?

    suspend fun saveOAuthCode(code: String?)

    fun getOAuthCode(): String?
}
