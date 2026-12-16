package com.navercorp.nid.oauth.domain.vo

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

/**
 * requestAuthorizationCode 요청의 결과
 *
 * 연동 앱 서버가 `/oauth2/token`으로 토큰을 교환할 때 사용하는 값
 *
 * @property authorizationCode 발급된 인가 코드 (토큰 교환 시 `code`로 전송)
 * @property codeVerifier 인가 요청에 사용한 PKCE code_verifier (토큰 교환 시 함께 전송)
 * @property redirectUri 인가 요청에 사용한 redirect_uri (토큰 교환 시 같은 값을 전송)
 * @property nonce openid scope를 포함한 인가 요청에서만 non-null
 */
@Parcelize
data class AuthorizationCodeResult(
    val authorizationCode: String,
    val codeVerifier: String,
    val redirectUri: String,
    val nonce: String?,
) : Parcelable
