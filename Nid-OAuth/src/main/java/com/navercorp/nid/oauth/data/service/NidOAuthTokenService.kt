package com.navercorp.nid.oauth.data.service

import com.navercorp.nid.oauth.data.dto.NidOAuthResponse
import retrofit2.Response
import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.POST

/**
 * `/oauth2/` 계열 RestApi 호출을 위한 Retrofit 인터페이스
 *
 * `client_secret`을 전송하지 않고 토큰 교환은 PKCE `code_verifier`로 수행
 */
internal interface NidOAuthTokenService {
    /**
     * 인가 코드로 access token 발급 요청
     *
     * @param clientId 앱 아이디
     * @param code 인가 요청으로 발급받은 authorization code
     * @param codeVerifier 인가 요청에 사용한 PKCE code_verifier
     * @param redirectUri 인가 요청에 사용한 redirect_uri
     */
    @FormUrlEncoded
    @POST("token")
    suspend fun requestAccessToken(
        @Field("client_id") clientId: String,
        @Field("code") code: String,
        @Field("code_verifier") codeVerifier: String,
        @Field("redirect_uri") redirectUri: String,
        @Field("grant_type") grantType: String = GRANT_TYPE_AUTHORIZATION_CODE,
    ): Response<NidOAuthResponse>

    /**
     * 발급받은 토큰 폐기 요청
     * 성공 시 본문 없이 상태코드만 내려와 [Unit]으로 받음
     *
     * @param clientId 앱 아이디
     * @param token 폐기할 access token
     */
    @FormUrlEncoded
    @POST("revoke")
    suspend fun requestRevoke(
        @Field("client_id") clientId: String,
        @Field("token") token: String,
        @Field("token_type_hint") tokenTypeHint: String = TOKEN_TYPE_HINT_ACCESS_TOKEN,
    ): Response<Unit>

    companion object {
        const val GRANT_TYPE_AUTHORIZATION_CODE = "authorization_code"
        const val TOKEN_TYPE_HINT_ACCESS_TOKEN = "access_token"
    }
}
