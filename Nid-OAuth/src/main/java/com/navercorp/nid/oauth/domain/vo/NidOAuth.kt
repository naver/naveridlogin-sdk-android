package com.navercorp.nid.oauth.domain.vo

import com.navercorp.nid.core.data.errorcode.NidOAuthErrorCode

data class NidOAuth(
    val accessToken: String,
    val tokenType: String,
    private val expiresInString: String,
    /**
     * id_token 원문 (openid scope를 요청하지 않으면 null)
     */
    val idToken: String? = null,
    val error: NidOAuthErrorCode,
    val errorDescription: String,
) {
    val expiresIn: Long
        get() = expiresInString.toLong()

    /**
     * 토큰 유효 여부
     *
     * v6부터 refresh_token을 발급받지 않아 accessToken만으로 판정
     */
    val isTokenValid: Boolean
        get() = accessToken.isNotEmpty()

    val isOAuthSuccess: Boolean
        get() = isTokenValid && error.code.isEmpty()

    val isOAuthInterrupted: Boolean
        get() = !isTokenValid && error.code.isEmpty()

    companion object {
        fun emptyWithError(
            error: NidOAuthErrorCode,
            errorDescription: String,
        ) = NidOAuth(
            accessToken = "",
            tokenType = "",
            expiresInString = "0",
            idToken = null,
            error = error,
            errorDescription = errorDescription,
        )
    }
}
