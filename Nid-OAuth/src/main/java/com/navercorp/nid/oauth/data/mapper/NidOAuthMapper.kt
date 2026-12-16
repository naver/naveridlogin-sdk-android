package com.navercorp.nid.oauth.data.mapper

import com.navercorp.nid.core.base.NidApiResult
import com.navercorp.nid.core.data.errorcode.NidOAuthErrorCode
import com.navercorp.nid.oauth.data.dto.NidOAuthResponse
import com.navercorp.nid.oauth.domain.vo.DisconnectResult
import com.navercorp.nid.oauth.domain.vo.NidOAuth

/**
 * DTO를 VO로 변환하는 Mapper
 * 실패할 경우, errorCode 및 errorDescription이 세팅된 빈 VO 반환
 */
internal object NidOAuthMapper {
    private const val DEFAULT_EXPIRES_IN_STR = "3600"

    fun toNidOAuth(response: NidApiResult<NidOAuthResponse>): NidOAuth = when (response) {
        is NidApiResult.Success -> {
            val data = response.data
            NidOAuth(
                accessToken = data.accessToken.orEmpty(),
                tokenType = data.tokenType.orEmpty(),
                expiresInString = data.expiresInString ?: DEFAULT_EXPIRES_IN_STR,
                idToken = data.idToken,
                error = NidOAuthErrorCode.fromString(data.error),
                errorDescription = data.errorDescription.orEmpty(),
            )
        }
        is NidApiResult.Failure -> {
            NidOAuth.emptyWithError(
                error = response.nidOAuthErrorCode,
                errorDescription = response.nidOAuthErrorDes,
            )
        }
        is NidApiResult.Exception -> {
            NidOAuth.emptyWithError(
                error = response.nidOAuthErrorCode,
                errorDescription = response.nidOAuthErrorDes,
            )
        }
    }

    /**
     * 본문 없는 revoke 응답을 VO로 변환
     *
     * 성공 여부는 HTTP 상태코드로만 판정하므로 [NidApiResult]의 분기를 그대로 따름
     */
    fun toDisconnectResult(response: NidApiResult<Unit>): DisconnectResult = when (response) {
        is NidApiResult.Success -> {
            DisconnectResult(
                error = NidOAuthErrorCode.NONE,
                errorDescription = "",
            )
        }
        is NidApiResult.Failure -> {
            DisconnectResult(
                error = response.nidOAuthErrorCode,
                errorDescription = response.nidOAuthErrorDes,
            )
        }
        is NidApiResult.Exception -> {
            DisconnectResult(
                error = response.nidOAuthErrorCode,
                errorDescription = response.nidOAuthErrorDes,
            )
        }
    }
}
