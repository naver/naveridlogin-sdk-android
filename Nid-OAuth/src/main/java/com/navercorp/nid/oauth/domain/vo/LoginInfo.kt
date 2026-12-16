package com.navercorp.nid.oauth.domain.vo

/**
 * 인가 요청의 결과와 토큰 교환에 필요한 값
 *
 * 네이버앱, 커스텀탭에서 회신된 인가 결과에 SDK가 보관하던 요청 값을 더해 조립
 *
 * @property oauthCode 발급된 인가 코드 (인가 실패 시 null)
 * @property errorCode 인가 실패 시 에러 코드
 * @property errorDesc 인가 실패 시 에러 설명
 * @property codeVerifier 인가 요청에 사용한 PKCE code_verifier (토큰 교환 시 함께 전송)
 * @property redirectUri 인가 요청에 사용한 redirect_uri (토큰 교환 시 같은 값을 전송)
 * @property nonce OpenID Connect 인가 요청에 사용한 nonce
 */
data class LoginInfo(
    val oauthCode: String?,
    val errorCode: String?,
    val errorDesc: String?,
    val codeVerifier: String,
    val redirectUri: String?,
    val nonce: String? = null,
)
