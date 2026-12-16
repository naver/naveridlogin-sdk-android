package com.navercorp.nid.oauth.domain.usecase

import com.navercorp.nid.core.data.errorcode.NidOAuthErrorCode
import com.navercorp.nid.oauth.domain.repository.OAuthRepository
import com.navercorp.nid.oauth.domain.vo.IdToken
import com.navercorp.nid.oauth.domain.vo.LoginInfo
import com.navercorp.nid.oauth.domain.vo.LoginOutcome
import com.navercorp.nid.oauth.domain.vo.LoginResult

/**
 * Login을 수행하는 UseCase
 */
internal class Login(
    private val oauthRepository: OAuthRepository,
) {
    /**
     * OAuth Code를 가지고 Access Token 요청 수행
     */
    suspend operator fun invoke(loginInfo: LoginInfo): LoginOutcome {
        val clientId = oauthRepository.getClientId().orEmpty()
        val oauthCode = loginInfo.oauthCode.orEmpty()

        // oauth 성공 / 실패 여부와 상관없이 Login 정보 저장
        saveLoginInfo(loginInfo)

        // 1. Access Token 요청
        // /oauth2/token은 client_secret, state를 받지 않고 PKCE code_verifier로 교환
        val oauthResult =
            oauthRepository.requestAccessToken(
                clientId = clientId,
                code = oauthCode,
                codeVerifier = loginInfo.codeVerifier,
                redirectUri = loginInfo.redirectUri.orEmpty(),
            )

        if (oauthResult.isOAuthInterrupted) {
            // 2. OAuth 진행 중 사용자가 취소한 경우 처리
            return fail(NidOAuthErrorCode.CLIENT_USER_CANCEL)
        }

        if (!oauthResult.isOAuthSuccess) {
            // 3. Access Token 요청이 실패한 경우 처리
            // 저장하는 설명과 반환하는 설명이 같아야 하므로 서버 error_description을 그대로 사용
            oauthRepository.saveLastErrorInfo(
                code = oauthResult.error.code,
                desc = oauthResult.errorDescription,
            )
            return LoginOutcome.Failure(oauthResult.error, oauthResult.errorDescription)
        }

        val idToken = IdToken.from(oauthResult.idToken)

        // 4. nonce를 실어 보냈을 때만 대조 — 보관 nonce 유무가 곧 openid 요청 여부
        val expectedNonce = loginInfo.nonce
        val actualNonce = expectedNonce?.let { idToken?.nonce }

        if (expectedNonce != null && actualNonce != expectedNonce) {
            // 신뢰할 수 없는 토큰이므로 저장하지 않음
            // id_token을 읽지 못한 경우와 서버가 다른 값을 에코한 경우를 코드로 구분
            return fail(
                if (actualNonce == null) {
                    NidOAuthErrorCode.INVALID_ID_TOKEN
                } else {
                    NidOAuthErrorCode.INVALID_NONCE
                },
            )
        }

        oauthRepository.saveOAuthResult(oauthResult)

        return LoginOutcome.Success(
            LoginResult(
                accessToken = oauthResult.accessToken,
                idToken = idToken,
            ),
        )
    }

    /**
     * SDK가 판정한 실패를 저장하고 반환 (설명은 에러 코드의 문구 사용)
     */
    private suspend fun fail(errorCode: NidOAuthErrorCode): LoginOutcome.Failure {
        oauthRepository.saveLastErrorInfo(
            code = errorCode.code,
            desc = errorCode.description,
        )
        return LoginOutcome.Failure(errorCode, errorCode.description)
    }

    private suspend fun saveLoginInfo(loginInfo: LoginInfo) {
        oauthRepository.apply {
            saveOAuthCode(loginInfo.oauthCode)
            saveLastErrorInfo(
                code = loginInfo.errorCode,
                desc = loginInfo.errorDesc,
            )
        }
    }
}
