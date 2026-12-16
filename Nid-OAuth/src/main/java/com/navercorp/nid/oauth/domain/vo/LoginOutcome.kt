package com.navercorp.nid.oauth.domain.vo

import com.navercorp.nid.core.data.errorcode.NidOAuthErrorCode

/**
 * 로그인 요청의 처리 결과
 *
 * SDK 내부 전달용으로, 연동 앱에는 성공 시의 [LoginResult]만 전달함
 */
internal sealed interface LoginOutcome {
    data class Success(
        val result: LoginResult,
    ) : LoginOutcome

    data class Failure(
        val error: NidOAuthErrorCode,
        val description: String,
    ) : LoginOutcome
}
