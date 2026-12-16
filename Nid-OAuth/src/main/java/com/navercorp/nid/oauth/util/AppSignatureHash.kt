package com.navercorp.nid.oauth.util

import android.content.Context
import android.content.pm.PackageManager
import android.content.pm.Signature
import android.os.Build
import android.util.Base64
import com.navercorp.nid.core.log.NidLog
import java.security.MessageDigest

/**
 * 연동 앱 서명 인증서 해시 생성기
 *
 * 커스텀 스킴 redirect_uri의 query 값으로 쓰이며, 개발자센터에 등록한 해시 중 하나와 같아야 함
 *
 * - 해시 대상 : 서명 인증서의 DER 인코딩 (keytool, Play Console의 SHA-256 지문과 같은 입력)
 * - 인코딩 : base64url, padding 없음 (퍼센트 인코딩이 필요한 `/`, `+`, `=`가 섞이지 않음)
 */
internal object AppSignatureHash {
    private const val TAG = "AppSignatureHash"
    private const val DIGEST_ALGORITHM = "SHA-256"
    private const val BASE64_URL_FLAGS = Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP

    /**
     * 현재 설치본의 서명 해시
     *
     * @return 서명 정보를 읽지 못하면 null
     */
    fun of(context: Context): String? = runCatching { currentSigners(context) }
        .onFailure { NidLog.e(TAG, "of() | failed to read signing certificates: ${it.message}") }
        .getOrNull()
        ?.let { hashOf(it) }

    /**
     * 서명 목록에서 redirect_uri에 실을 해시 1개 선택
     *
     * 다중 서명 앱은 배열 순서가 보장되지 않아 정렬 후 가장 앞의 값으로 고정
     *
     * @return 목록이 비어 있으면 null
     */
    fun hashOf(signers: List<Signature>): String? = signers.minOfOrNull { encode(it.toByteArray()) }

    private fun encode(certificate: ByteArray): String {
        val digest = MessageDigest.getInstance(DIGEST_ALGORITHM).digest(certificate)
        return Base64.encodeToString(digest, BASE64_URL_FLAGS)
    }

    /**
     * 현재 유효한 서명 인증서 목록
     */
    @Suppress("DEPRECATION")
    private fun currentSigners(context: Context): List<Signature> {
        val packageManager = context.packageManager
        val packageName = context.packageName

        // 1. API 28 미만 — 키 교체(APK Signature Scheme v3)가 없어 `GET_SIGNATURES`로 충분
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            return packageManager
                .getPackageInfo(packageName, PackageManager.GET_SIGNATURES)
                .signatures
                ?.toList()
                .orEmpty()
        }

        // 2. API 28 이상 — signingInfo, 키 교체 이력이 있으면 마지막(현재) 키만 사용
        // - `GET_SIGNATURES`는 키 교체 앱에 가장 오래된 키를 돌려주므로 사용하지 않음
        val signingInfo = packageManager
            .getPackageInfo(packageName, PackageManager.GET_SIGNING_CERTIFICATES)
            .signingInfo
            ?: return emptyList()

        return if (signingInfo.hasMultipleSigners()) {
            signingInfo.apkContentsSigners?.toList().orEmpty()
        } else {
            listOfNotNull(signingInfo.signingCertificateHistory?.lastOrNull())
        }
    }
}
