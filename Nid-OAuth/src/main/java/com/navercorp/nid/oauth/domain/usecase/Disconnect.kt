package com.navercorp.nid.oauth.domain.usecase

import com.navercorp.nid.oauth.domain.repository.OAuthRepository
import com.navercorp.nid.oauth.domain.vo.DisconnectResult

/**
 * 서버에 토큰 폐기 요청하는 Usecase
 *
 * 로컬 토큰 삭제는 호출자가 폐기 성공을 확인한 뒤 [Logout]으로 수행함
 */
internal class Disconnect(
    private val oauthRepository: OAuthRepository,
) {
    suspend operator fun invoke(): DisconnectResult {
        val clientId = oauthRepository.getClientId().orEmpty()
        val accessToken = oauthRepository.getAccessToken().orEmpty()

        return oauthRepository.requestRevokeToken(
            clientId = clientId,
            accessToken = accessToken,
        )
    }
}
