package com.navercorp.nid.oauth.util

import android.util.Base64
import java.math.BigInteger
import java.security.SecureRandom

/**
 * OAuth 인가 요청에 사용하는 난수 생성기
 */
internal object OAuthRandomGenerator {
    private const val STATE_BIT_LENGTH = 130
    private const val STATE_RADIX = 32
    private const val NONCE_BYTE_LENGTH = 32
    private const val BASE64_URL_FLAGS = Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP

    /**
     * CSRF 방어용 state 생성 (콜백으로 돌아온 값과 대조)
     *
     * 130비트 난수의 32진수 문자열(`[0-9a-v]` 23~26자)이라 URL 인코딩 불필요
     */
    fun generateState(): String = BigInteger(STATE_BIT_LENGTH, SecureRandom()).toString(STATE_RADIX)

    /**
     * OpenID Connect nonce 생성
     * 32바이트 난수를 base64url(padding 없음) 인코딩한 43자 문자열
     */
    fun generateNonce(): String {
        val randomBytes = ByteArray(NONCE_BYTE_LENGTH)
        SecureRandom().nextBytes(randomBytes)
        return Base64.encodeToString(randomBytes, BASE64_URL_FLAGS)
    }
}
