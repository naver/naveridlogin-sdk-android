package com.navercorp.nid.oauth.sample.domain.usecase

import android.util.Base64
import com.navercorp.nid.oauth.sample.data.datasource.JwksDataSource
import com.navercorp.nid.oauth.sample.domain.exception.NidFailure
import com.navercorp.nid.oauth.sample.domain.vo.IdTokenVerification
import com.navercorp.nid.oauth.sample.domain.vo.IdTokenVerification.Check
import com.navercorp.nid.oauth.sample.domain.vo.IdTokenVerification.Result
import com.navercorp.nid.oauth.sample.domain.vo.JsonWebKey
import org.json.JSONObject
import java.math.BigInteger
import java.security.KeyFactory
import java.security.Signature
import java.security.spec.RSAPublicKeySpec
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * SDK는 payload만 읽고 서명은 검증하지 않음
 * 검증은 토큰을 받아 쓰는 쪽의 몫이라 그 방법을 보임
 */
class VerifyIdToken(
    private val jwks: JwksDataSource = JwksDataSource(),
) {
    /**
     * @param expectedNonce 인가 요청에 실었던 nonce (null이면 대조를 건너뜀)
     */
    suspend operator fun invoke(
        idToken: String,
        clientId: String,
        expectedNonce: String? = null,
    ): IdTokenVerification {
        val segments = idToken.split(".")
        if (segments.size != JWT_SEGMENT_COUNT) {
            throw NidFailure(FAILURE_CODE, "JWT 형식이 아니다 — 세그먼트 ${segments.size}개")
        }

        val (headerSegment, payloadSegment, signatureSegment) = segments
        val header = decodeJson(headerSegment, "header")
        val payload = decodeJson(payloadSegment, "payload")

        val kid = header.optString("kid").ifEmpty {
            throw NidFailure(FAILURE_CODE, "header 에 kid 가 없다")
        }
        val key = jwks.fetchKey(kid) ?: throw NidFailure(FAILURE_CODE, "kid=$kid 에 맞는 키가 JWKS 에 없다")
        val signatureValid = verifySignature(headerSegment, payloadSegment, signatureSegment, key)

        val now = System.currentTimeMillis() / MILLIS_PER_SECOND
        val issuer = payload.optString("iss")
        val audience = payload.optString("aud")
        val expiresAt = payload.optLong("exp")
        val issuedAt = payload.optLong("iat")
        val nonce = payload.optString("nonce").ifEmpty { null }

        val checks = listOf(
            Check("alg", header.optString("alg"), Result.SKIPPED),
            Check("kid", kid, Result.SKIPPED),
            Check("signature", if (signatureValid) "일치" else "불일치", signatureValid.toResult()),
            Check("iss", issuer, (issuer == EXPECTED_ISSUER).toResult()),
            Check("aud", audience, (audience == clientId).toResult()),
            Check("sub", payload.optString("sub"), Result.SKIPPED),
            Check("exp", "${format(expiresAt)} (${expiresAt - now}초)", (expiresAt > now).toResult()),
            Check("iat", format(issuedAt), (issuedAt <= now + IAT_LEEWAY_SECONDS).toResult()),
            Check(
                name = "nonce",
                value = nonce ?: "없음",
                result = if (expectedNonce == null) Result.SKIPPED else (nonce == expectedNonce).toResult(),
            ),
        )

        return IdTokenVerification(
            isValid = checks.none { it.result == Result.FAIL },
            checks = checks,
        )
    }

    private fun Boolean.toResult(): Result = if (this) Result.PASS else Result.FAIL

    private fun decodeJson(
        segment: String,
        name: String,
    ): JSONObject = runCatching { JSONObject(String(Base64.decode(segment, BASE64_FLAGS), Charsets.UTF_8)) }
        .getOrElse { throw NidFailure(FAILURE_CODE, "$name 디코딩 실패 — ${it.message}") }

    private fun verifySignature(
        headerSegment: String,
        payloadSegment: String,
        signatureSegment: String,
        key: JsonWebKey,
    ): Boolean {
        val modulus = BigInteger(1, Base64.decode(key.modulus, BASE64_FLAGS))
        val exponent = BigInteger(1, Base64.decode(key.exponent, BASE64_FLAGS))
        val publicKey = KeyFactory.getInstance("RSA").generatePublic(RSAPublicKeySpec(modulus, exponent))

        return Signature.getInstance("SHA256withRSA").run {
            initVerify(publicKey)
            update("$headerSegment.$payloadSegment".toByteArray(Charsets.US_ASCII))
            verify(Base64.decode(signatureSegment, BASE64_FLAGS))
        }
    }

    private fun format(epochSeconds: Long): String = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
        .format(Date(epochSeconds * MILLIS_PER_SECOND))

    private companion object {
        /** 네아로가 발급한 id_token의 iss 값 */
        const val EXPECTED_ISSUER = "https://nid.naver.com"

        /** 기기 시계가 서버보다 조금 빨라도 iat를 통과시킬 여유 */
        const val IAT_LEEWAY_SECONDS = 300L

        /** JWT는 base64url이며 패딩이 없음 */
        const val BASE64_FLAGS = Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP

        const val FAILURE_CODE = "id_token_verification_failed"
        const val JWT_SEGMENT_COUNT = 3
        const val MILLIS_PER_SECOND = 1000L
    }
}
