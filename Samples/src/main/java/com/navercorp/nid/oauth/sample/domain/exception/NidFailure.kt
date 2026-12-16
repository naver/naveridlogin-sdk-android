package com.navercorp.nid.oauth.sample.domain.exception

/** SDK는 실패를 예외가 아니라 errorCode, errorDesc 두 문자열로 알림 */
class NidFailure(
    val errorCode: String,
    val errorDescription: String,
) : Exception("errorCode:$errorCode, errorDesc:$errorDescription")
