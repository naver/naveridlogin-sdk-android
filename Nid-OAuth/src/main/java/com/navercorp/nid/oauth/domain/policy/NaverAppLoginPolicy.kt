package com.navercorp.nid.oauth.domain.policy

import com.navercorp.nid.oauth.domain.vo.NaverAppGate

/**
 * 설치된 네이버앱 버전과 prompt로 OAuth 인가 요청 가능 여부 판정
 *
 * 설치 여부는 호출자가 확인한 뒤 [resolve]를 호출함
 */
internal object NaverAppLoginPolicy {
    const val PKCE_SUPPORT_NAVER_APP_MIN_VERSION = 12_25_00_00L
    const val AUTH_TYPE_SUPPORT_NAVER_APP_MIN_VERSION = 11_16_00_00L

    fun resolve(
        prompt: String?,
        naverAppVersion: Long,
    ): NaverAppGate = when {
        prompt != null && naverAppVersion < AUTH_TYPE_SUPPORT_NAVER_APP_MIN_VERSION -> NaverAppGate.AUTH_TYPE_UNSUPPORTED
        naverAppVersion < PKCE_SUPPORT_NAVER_APP_MIN_VERSION -> NaverAppGate.PKCE_UNSUPPORTED
        else -> NaverAppGate.AVAILABLE
    }
}
