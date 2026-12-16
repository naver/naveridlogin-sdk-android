package com.navercorp.nid.oauth.data.repository

import com.navercorp.nid.core.data.datastore.DataStoreKey
import com.navercorp.nid.core.data.datastore.OAuthLocalDataSource
import com.navercorp.nid.core.data.errorcode.NidOAuthErrorCode
import com.navercorp.nid.core.log.NidLog
import com.navercorp.nid.oauth.data.datasource.NidOAuthRemoteDataSource
import com.navercorp.nid.oauth.domain.repository.OAuthRepository
import com.navercorp.nid.oauth.domain.vo.DisconnectResult
import com.navercorp.nid.oauth.domain.vo.LastErrorInfo
import com.navercorp.nid.oauth.domain.vo.NidOAuth

/**
 * OAuth 관련 Repository
 * - 네아로 SDK Api 호출
 * - OAuth 관련 데이터 로컬 저장소 save & load
 *
 * @param nidOAuthLocalDataSource 로컬 저장소인 NidDataStore
 * @param nidOAuthRemoteDataSource OAuth 관련 Api 호출을 위한 dataSource
 */
internal class NidOAuthRepository(
    private val nidOAuthLocalDataSource: OAuthLocalDataSource,
    private val nidOAuthRemoteDataSource: NidOAuthRemoteDataSource,
) : OAuthRepository {
    /**
     * 네아로 API 호출
     */
    override suspend fun requestAccessToken(
        clientId: String,
        code: String,
        codeVerifier: String,
        redirectUri: String,
    ): NidOAuth = nidOAuthRemoteDataSource.requestAccessToken(
        clientId = clientId,
        code = code,
        codeVerifier = codeVerifier,
        redirectUri = redirectUri,
    )

    override suspend fun requestRevokeToken(
        clientId: String,
        accessToken: String,
    ): DisconnectResult = nidOAuthRemoteDataSource.revokeToken(
        clientId = clientId,
        accessToken = accessToken,
    )

    /**
     * OAuth Result 저장
     */
    override suspend fun saveOAuthResult(oauthResult: NidOAuth) {
        saveAccessToken(oauthResult.accessToken)
        saveTokenType(oauthResult.tokenType)
        saveLastErrorInfo(oauthResult.error.code, oauthResult.errorDescription)

        // 현재 시간 + expiresIn으로 expiresAt 계산
        val expiresAt = System.currentTimeMillis() / MILLISECONDS_PER_SECOND + oauthResult.expiresIn
        saveAccessTokenExpiresAt(expiresAt)
    }

    /**
     * accessToken 저장 및 접근
     */
    override suspend fun saveAccessToken(token: String?) {
        nidOAuthLocalDataSource.save(DataStoreKey.ACCESS_TOKEN.key, token)
    }

    override fun getAccessToken(): String? {
        val token =
            nidOAuthLocalDataSource.load(DataStoreKey.ACCESS_TOKEN.key, null)
                ?: return null

        // expires time 검증 후 return 해줌
        val isTokenValid = System.currentTimeMillis() / MILLISECONDS_PER_SECOND - getAccessTokenExpiresAt() < 0
        return if (isTokenValid) {
            token
        } else {
            NidLog.i(TAG, "access token is expired.")
            null
        }
    }

    /**
     * accessToken 만료 시간 저장 및 접근
     */
    override suspend fun saveAccessTokenExpiresAt(expiresAt: Long) {
        nidOAuthLocalDataSource.save(DataStoreKey.EXPIRES_AT.key, expiresAt)
    }

    override fun getAccessTokenExpiresAt(): Long = nidOAuthLocalDataSource.load(DataStoreKey.EXPIRES_AT.key, 0L)

    /**
     * token type 저장 및 접근
     */
    override suspend fun saveTokenType(tokenType: String?) {
        nidOAuthLocalDataSource.save(DataStoreKey.TOKEN_TYPE.key, tokenType)
    }

    override fun getTokenType(): String? = nidOAuthLocalDataSource.load(DataStoreKey.TOKEN_TYPE.key, null)

    /**
     * 마지막 에러 정보 저장 및 접근
     */
    override suspend fun saveLastErrorInfo(
        code: String?,
        desc: String?,
    ) {
        nidOAuthLocalDataSource.save(DataStoreKey.LAST_ERROR_CODE.key, code)
        nidOAuthLocalDataSource.save(DataStoreKey.LAST_ERROR_DESC.key, desc)
    }

    override fun getLastErrorInfo(): LastErrorInfo {
        val errorCodeStr = nidOAuthLocalDataSource.load(DataStoreKey.LAST_ERROR_CODE.key, "")
        val errorCode = NidOAuthErrorCode.INSTANCE.fromString(errorCodeStr)
        val desc = nidOAuthLocalDataSource.load(DataStoreKey.LAST_ERROR_DESC.key, null)
        return LastErrorInfo(errorCode, desc)
    }

    /**
     * clientId 저장 및 접근
     */
    override suspend fun saveClientId(clientId: String?) = nidOAuthLocalDataSource.save(DataStoreKey.CLIENT_ID.key, clientId)

    override fun getClientId(): String? = nidOAuthLocalDataSource.load(DataStoreKey.CLIENT_ID.key, null)

    /**
     * clientName 저장 및 접근
     */

    override suspend fun saveClientName(clientName: String?) = nidOAuthLocalDataSource.save(DataStoreKey.CLIENT_NAME.key, clientName)

    override fun getClientName(): String? = nidOAuthLocalDataSource.load(DataStoreKey.CLIENT_NAME.key, null)

    /**
     * OAuth code 저장 및 접근
     */
    override suspend fun saveOAuthCode(code: String?) = nidOAuthLocalDataSource.save(DataStoreKey.OAUTH_CODE.key, code)

    override fun getOAuthCode(): String? = nidOAuthLocalDataSource.load(DataStoreKey.OAUTH_CODE.key, null)

    companion object {
        private const val TAG = "NidOAuthRepository"
        private const val MILLISECONDS_PER_SECOND = 1000
    }
}
