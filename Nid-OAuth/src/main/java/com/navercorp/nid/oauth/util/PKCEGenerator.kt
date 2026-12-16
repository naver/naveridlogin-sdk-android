package com.navercorp.nid.oauth.util

import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom

/**
 * PKCE(Proof Key for Code Exchange) 파라미터 생성기
 */
internal object PKCEGenerator {
    /**
     * code_challenge 생성 방식
     * 네아로는 `plain`을 지원하지 않음
     */
    const val CODE_CHALLENGE_METHOD = "S256"

    private const val CODE_VERIFIER_BYTE_LENGTH = 32
    private const val DIGEST_ALGORITHM = "SHA-256"
    private const val BASE64_URL_FLAGS = Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP

    /**
     * code_verifier 생성
     *
     * 32바이트 난수를 base64url(padding 없음) 인코딩한 43자 `[A-Za-z0-9-_]` 문자열
     */
    fun generateCodeVerifier(): String {
        val randomBytes = ByteArray(CODE_VERIFIER_BYTE_LENGTH)
        SecureRandom().nextBytes(randomBytes)
        return Base64.encodeToString(randomBytes, BASE64_URL_FLAGS)
    }

    /**
     * code_challenge 생성
     *
     * @param codeVerifier [generateCodeVerifier]로 생성한 code_verifier (43~128자 unreserved 문자만 허용)
     *   US_ASCII 변환 시 매핑 불가 문자는 `?`로 치환되어 서버 PKCE 검증에 실패함
     * @return BASE64URL(SHA-256(codeVerifier)), padding 없음
     */
    fun generateCodeChallenge(codeVerifier: String): String {
        val digest =
            MessageDigest
                .getInstance(DIGEST_ALGORITHM)
                .digest(codeVerifier.toByteArray(Charsets.US_ASCII))
        return Base64.encodeToString(digest, BASE64_URL_FLAGS)
    }
}
