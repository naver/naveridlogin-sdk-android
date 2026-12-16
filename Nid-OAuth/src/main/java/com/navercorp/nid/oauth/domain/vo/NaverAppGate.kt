package com.navercorp.nid.oauth.domain.vo

/**
 * 설치된 네이버앱으로 OAuth 인가 요청을 시도할 수 있는지에 대한 판정 결과
 */
enum class NaverAppGate {
    /** PKCE 포함 정상 인가 요청 가능 */
    AVAILABLE,

    /** 재동의(prompt) 요청인데 구버전 -> 마켓으로 유도 (NEED_APP_UPDATE) */
    AUTH_TYPE_UNSUPPORTED,

    /** PKCE 파라미터를 전달하지 못하는 구버전 -> customTab으로 조용히 폴백 */
    PKCE_UNSUPPORTED,
}
