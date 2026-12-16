package com.navercorp.nid.oauth.domain.vo

import android.os.Parcelable
import android.util.Base64
import com.google.gson.Gson
import com.google.gson.JsonSyntaxException
import com.navercorp.nid.core.log.NidLog
import kotlinx.parcelize.IgnoredOnParcel
import kotlinx.parcelize.Parcelize
import java.util.Date

/**
 * OIDC ID Token (JWT)
 *
 * payload의 claim만 읽으며 **서명은 검증하지 않음**
 * 서명 검증은 토큰을 받아 쓰는 3rdParty에서 진행
 *
 * 직렬화 대상은 [rawValue]뿐이고 [claims]는 복원 후 다시 디코딩
 *
 * @property rawValue JWT 원문
 * @property claims payload를 디코딩한 claim 맵
 */
@Parcelize
class IdToken private constructor(
    val rawValue: String,
) : Parcelable {
    @IgnoredOnParcel
    val claims: Map<String, Any?> by lazy {
        decodeClaims(rawValue.split(SEGMENT_DELIMITER)[JWT_PAYLOAD_INDEX]).orEmpty()
    }

    /**
     * 인가 요청에 실었던 nonce (회신 대조에 사용)
     */
    val nonce: String?
        get() = claims[CLAIM_NONCE] as? String

    /**
     * 만료 시각
     *
     * Gson 설정에 따라 Double 또는 Long이 될 수 있어 [Number]로 받음
     */
    val expiresAt: Date?
        get() = (claims[CLAIM_EXP] as? Number)
            ?.let { Date((it.toDouble() * MILLISECONDS_PER_SECOND).toLong()) }

    /**
     * 만료 여부
     *
     * exp는 필수 claim이라 없으면 만료로 간주
     */
    val isExpired: Boolean
        get() = expiresAt?.before(Date()) ?: true

    companion object {
        private const val TAG = "IdToken"

        private const val CLAIM_NONCE = "nonce"
        private const val CLAIM_EXP = "exp"

        private const val SEGMENT_DELIMITER = "."
        private const val JWT_SEGMENT_COUNT = 3
        private const val JWT_PAYLOAD_INDEX = 1
        private const val MILLISECONDS_PER_SECOND = 1000

        private const val BASE64_URL_FLAGS = Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP

        /**
         * JWT 문자열 디코딩 (서명 검증은 하지 않음)
         *
         * 세그먼트 수가 맞지 않거나 base64, JSON 파싱에 실패하면 null 반환
         */
        internal fun from(rawValue: String?): IdToken? {
            if (rawValue.isNullOrEmpty()) {
                return null
            }

            val segments = rawValue.split(SEGMENT_DELIMITER)
            if (segments.size != JWT_SEGMENT_COUNT) {
                NidLog.e(TAG, "from() | invalid segment count: ${segments.size}")
                return null
            }

            // 디코딩 가능 여부만 판정하고 claims는 필요할 때 다시 읽음
            decodeClaims(segments[JWT_PAYLOAD_INDEX]) ?: return null
            return IdToken(rawValue = rawValue)
        }

        private fun decodeClaims(payload: String): Map<String, Any?>? = try {
            val decoded = String(Base64.decode(payload, BASE64_URL_FLAGS))
            @Suppress("UNCHECKED_CAST")
            Gson().fromJson(decoded, Map::class.java) as? Map<String, Any?>
        } catch (e: IllegalArgumentException) {
            NidLog.e(TAG, "decodeClaims() | base64 decode failed. ${e.javaClass.simpleName}")
            null
        } catch (e: JsonSyntaxException) {
            NidLog.e(TAG, "decodeClaims() | json parse failed. ${e.javaClass.simpleName}")
            null
        }
    }
}
