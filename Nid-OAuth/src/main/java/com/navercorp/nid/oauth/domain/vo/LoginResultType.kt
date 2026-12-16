package com.navercorp.nid.oauth.domain.vo

/**
 * 로그인 결과의 형태를 정의한 클래스
 */
internal enum class LoginResultType {
    /** requestLogin 진입 — SDK가 토큰 교환까지 수행하고 Access Token 반환 */
    ACCESS_TOKEN,

    /** requestAuthorizationCode 진입 — SDK는 인가 코드까지만 반환, 토큰 교환은 연동 앱 서버가 수행 */
    AUTHORIZATION_CODE,
}
