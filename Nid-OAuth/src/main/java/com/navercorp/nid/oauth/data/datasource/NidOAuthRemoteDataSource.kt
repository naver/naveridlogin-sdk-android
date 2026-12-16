package com.navercorp.nid.oauth.data.datasource

import com.navercorp.nid.core.base.handleApiResult
import com.navercorp.nid.oauth.data.mapper.NidOAuthMapper
import com.navercorp.nid.oauth.data.service.NidOAuthTokenService
import com.navercorp.nid.oauth.domain.vo.DisconnectResult
import com.navercorp.nid.oauth.domain.vo.NidOAuth

/**
 * OAuth 관련 네아로 SDK Api 호출을 위한 dataSource
 */
internal class NidOAuthRemoteDataSource(
    private val nidOAuthTokenService: NidOAuthTokenService,
) {
    /**
     * code로 access token 발급 요청
     *
     * @param clientId 앱 아이디
     * @param code 인증 성공 후 전달 받은 code
     * @param codeVerifier 인가 요청에 사용한 PKCE code_verifier
     * @param redirectUri 인가 요청에 사용한 redirect_uri
     */
    suspend fun requestAccessToken(
        clientId: String,
        code: String,
        codeVerifier: String,
        redirectUri: String,
    ): NidOAuth {
        val apiResult =
            handleApiResult {
                nidOAuthTokenService.requestAccessToken(
                    clientId = clientId,
                    code = code,
                    codeVerifier = codeVerifier,
                    redirectUri = redirectUri,
                )
            }
        return NidOAuthMapper.toNidOAuth(apiResult)
    }

    /**
     * 발급받은 토큰 폐기 요청
     * 성공 응답은 본문 없이 상태코드만 내려옴
     *
     * @param clientId 앱 아이디
     * @param accessToken 폐기할 access token
     */
    suspend fun revokeToken(
        clientId: String,
        accessToken: String,
    ): DisconnectResult {
        val apiResult =
            handleApiResult {
                nidOAuthTokenService.requestRevoke(
                    clientId = clientId,
                    token = accessToken,
                )
            }
        return NidOAuthMapper.toDisconnectResult(apiResult)
    }
}
