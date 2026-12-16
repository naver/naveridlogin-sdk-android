package com.navercorp.nid.oauth.domain.vo

/**
 * 인가 요청에 사용할 scope
 *
 * 로그인 방식은 scope 집합으로만 구분
 * endpoint는 scope와 무관하게 `/oauth2/`로 공통
 */
sealed class NidScope(
    internal val scopeValue: String,
) {
    /**
     * 기본 scope (프로필 조회 권한 요청)
     */
    object Profile : NidScope("profile")

    /**
     * OpenID Connect 로그인을 위한 scope
     */
    object OpenID : NidScope("openid")

    /**
     * 정의되지 않은 scope를 직접 지정
     *
     * @property value scope 문자열 (공백으로 구분해 여러 개를 넣어도 개별 scope로 다룸)
     */
    data class Custom(
        val value: String,
    ) : NidScope(value)

    companion object {
        internal fun containsOpenIDScope(scope: String): Boolean = scope.split(SCOPE_DELIMITER)
            .contains(OpenID.scopeValue)
    }
}

/**
 * 인가 요청에 실을 scope 파라미터 값 조립
 *
 * 공백으로 나눠 개별 scope로 다루고, 빈 값과 중복을 제거한 뒤 정렬해 조립
 *
 * @return 공백으로 구분된 scope 문자열 (입력 순서에 영향받지 않음)
 */
internal fun Set<NidScope>.toScopeValue(): String {
    return asSequence()
        .flatMap { it.scopeValue.split(SCOPE_DELIMITER) }
        .filter { it.isNotEmpty() }
        .distinct()
        .sorted()
        .joinToString(SCOPE_DELIMITER.toString())
}

private const val SCOPE_DELIMITER = ' '
