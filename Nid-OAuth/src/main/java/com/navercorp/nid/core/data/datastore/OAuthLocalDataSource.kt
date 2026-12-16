package com.navercorp.nid.core.data.datastore

/**
 * NidOAuthLocalDataSource 인터페이스
 */
internal interface OAuthLocalDataSource {
    suspend fun save(
        key: String,
        value: Int,
    )

    suspend fun save(
        key: String,
        value: Long,
    )

    suspend fun save(
        key: String,
        value: String?,
    )

    suspend fun save(
        key: String,
        value: Boolean,
    )

    suspend fun save(
        key: String,
        value: Float,
    )

    suspend fun save(
        key: String,
        value: Double,
    )

    fun load(
        key: String,
        defaultValue: Int,
    ): Int

    fun load(
        key: String,
        defaultValue: Long,
    ): Long

    fun load(
        key: String,
        defaultValue: String?,
    ): String?

    fun load(
        key: String,
        defaultValue: Boolean,
    ): Boolean

    fun load(
        key: String,
        defaultValue: Float,
    ): Float

    fun load(
        key: String,
        defaultValue: Double,
    ): Double

    /**
     * 저장된 값 삭제
     */
    suspend fun remove(vararg keys: String)

    /**
     * 구버전이 남긴 refresh_token, client_secret 삭제 (v6.0.0부터 미사용, 초기화 시 1회)
     */
    suspend fun removeDeprecatedKeys() = remove(
        DataStoreKey.REFRESH_TOKEN.key,
        DataStoreKey.CLIENT_SECRET.key,
    )
}
