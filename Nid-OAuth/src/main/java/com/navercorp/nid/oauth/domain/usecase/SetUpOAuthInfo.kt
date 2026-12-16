package com.navercorp.nid.oauth.domain.usecase

import com.navercorp.nid.oauth.domain.repository.OAuthRepository

/**
 * OAuth 관련 정보 세팅 Usecase
 */
internal class SetUpOAuthInfo(
    private val oauthRepository: OAuthRepository,
) {
    suspend fun initData(
        clientId: String?,
        clientName: String?,
        lastErrorCode: String,
        lastErrorDesc: String,
    ) {
        oauthRepository.apply {
            saveClientId(clientId)
            saveClientName(clientName)
            saveLastErrorInfo(
                code = lastErrorCode,
                desc = lastErrorDesc,
            )
        }
    }

    suspend fun setUpLastErrorInfo(
        errorCode: String,
        errorDesc: String,
    ) {
        oauthRepository.apply {
            saveLastErrorInfo(
                code = errorCode,
                desc = errorDesc,
            )
        }
    }
}
