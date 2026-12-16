package com.navercorp.nid.oauth.domain.vo

import com.navercorp.nid.core.data.errorcode.NidOAuthErrorCode

/**
 * 연동 해제 결과
 *
 * `/oauth2/revoke`는 성공 시 본문이 없어 상태코드로만 판정함
 * 생성은 [com.navercorp.nid.oauth.data.mapper.NidOAuthMapper.toDisconnectResult]로만 함
 *
 * @property error 실패 시 에러 코드 (성공 시 [NidOAuthErrorCode.NONE])
 * @property errorDescription 실패 시 에러 설명
 */
data class DisconnectResult(
    val error: NidOAuthErrorCode,
    val errorDescription: String,
) {
    val isDisconnectSuccess: Boolean
        get() = error == NidOAuthErrorCode.NONE
}
