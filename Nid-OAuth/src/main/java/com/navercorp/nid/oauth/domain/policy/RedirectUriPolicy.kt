package com.navercorp.nid.oauth.domain.policy

import java.net.URI

/**
 * 인가 요청에 실을 redirect_uri 조립 규칙
 *
 * 인가 요청과 토큰 교환에 동일한 값을 넘겨야 함
 */
internal object RedirectUriPolicy {
    private const val SCHEME = "nidlogin"
    private const val PATH = "oauth2redirect"
    private const val SIGNATURE_KEY = "nid_key_hash"
    private const val HTTPS_SCHEME = "https"

    /**
     * 커스텀 스킴 redirect_uri 조립
     *
     * @param signatureHash 연동 앱 서명 해시, base64url (개발자센터에 등록한 값 중 하나와 같아야 함)
     * @return 패키지명이나 서명 해시가 비어 있으면 null
     */
    fun of(
        packageName: String?,
        signatureHash: String?,
    ): String? {
        if (packageName.isNullOrEmpty() || signatureHash.isNullOrEmpty()) {
            return null
        }

        // nidlogin://{PACKAGE_NAME}/oauth2redirect?nid_key_hash={SIGNATURE_HASH}
        return "$SCHEME://$packageName/$PATH?$SIGNATURE_KEY=$signatureHash"
    }

    /**
     * 연동 앱이 등록한 App Link(HTTPS) redirect_uri 형식 검증
     *
     * 형식만 확인함
     * 소유권 증명은 OS의 assetlinks.json, 등록값 대조는 서버가 수행
     *
     * 1. https, host 필수
     * 2. fragment 거부
     * 3. userinfo 거부 (피싱 위험)
     * 4. query 거부 — 회신 파라미터와 키가 겹칠 경우 잘못된 값 획득 방어
     * 5. path, port — 막지 않음
     *
     * @param url 연동 앱이 initialize로 넘긴 App Link URL
     * @return 형식이 어긋나면 null — 호출부는 커스텀 스킴으로 대체
     */
    fun httpsRedirectUriOrNull(url: String?): String? {
        val target = url?.takeIf { it.isNotEmpty() } ?: return null
        val uri = runCatching { URI(target) }.getOrNull() ?: return null

        val isHttps = uri.scheme?.lowercase() == HTTPS_SCHEME
        val hasHost = uri.host?.isNotEmpty() == true
        val hasForbiddenPart = uri.userInfo != null || uri.query != null || uri.fragment != null

        return target.takeIf { isHttps && hasHost && !hasForbiddenPart }
    }
}
