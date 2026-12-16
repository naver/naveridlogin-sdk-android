package com.navercorp.nid.oauth.util

import com.navercorp.nid.oauth.domain.vo.LoginResult

/**
 * 로그인 결과를 값으로 받는 콜백
 *
 * [NidOAuthCallback]은 logout, disconnect와 공유해 성공 값이 없으므로 로그인용으로 분리
 */
interface NidLoginCallback {
    /**
     * @param result 발급된 토큰 (openid scope를 요청했다면 [LoginResult.idToken]이 non-null)
     */
    fun onSuccess(result: LoginResult)

    fun onFailure(
        errorCode: String,
        errorDesc: String,
    )
}
