package com.navercorp.nid.core.data.datastore

/**
 * DataStore에 저장되는 key 값들
 */
internal enum class DataStoreKey(
    val key: String,
) {
    ACCESS_TOKEN("ACCESS_TOKEN"),
    EXPIRES_AT("EXPIRES_AT"),
    CLIENT_ID("CLIENT_ID"),
    CLIENT_NAME("CLIENT_NAME"),
    TOKEN_TYPE("TOKEN_TYPE"),
    LAST_ERROR_CODE("LAST_ERROR_CODE"),
    LAST_ERROR_DESC("LAST_ERROR_DESC"),
    OAUTH_INIT_STATE("OAUTH_INIT_STATE"),
    OAUTH_CODE("OAUTH_CODE"),
    OAUTH_CHECK_STATE("OAUTH_CHECK_STATE"),
    OAUTH_ERROR_CODE("OAUTH_ERROR_CODE"),
    OAUTH_ERROR_DESCRIPTION("OAUTH_ERROR_DESCRIPTION"),

    /**
     * v6.0.0부터 refresh_token, client_secret은 저장하지 않음
     * 구버전 잔존값을 초기화 시 삭제하기 위해 키만 유지
     */
    REFRESH_TOKEN("REFRESH_TOKEN"),
    CLIENT_SECRET("CLIENT_SECRET"),
}
